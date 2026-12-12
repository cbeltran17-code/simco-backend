package pe.simco.aqua.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.simco.aqua.domain.Geo;
import pe.simco.aqua.dto.Sprint2Dto.AsignacionRuta;
import pe.simco.aqua.dto.Sprint2Dto.Competicion;
import pe.simco.aqua.dto.Sprint2Dto.GrupoCarrera;
import pe.simco.aqua.dto.Sprint2Dto.Largada;
import pe.simco.aqua.exception.ApiException;
import pe.simco.aqua.exception.CodigoError;
import pe.simco.aqua.repository.CompeticionRepository;
import pe.simco.aqua.repository.RutaRepository;

/** HU-05: estado de la competición, grupos y largadas (docs/integracion-backend-sprint2.md §2 y §5.1). */
@Service
public class CompeticionService {
    private final EventoService eventos;
    private final CompeticionRepository competicion;
    private final RutaRepository rutas;
    private final SupervisionService supervision;

    public CompeticionService(EventoService eventos, CompeticionRepository competicion, RutaRepository rutas,
                              SupervisionService supervision) {
        this.eventos = eventos;
        this.competicion = competicion;
        this.rutas = rutas;
        this.supervision = supervision;
    }

    @Transactional(readOnly = true)
    public Competicion estado() {
        String evento = evento();
        List<Largada> largadas = competicion.largadas(evento);
        Optional<Instant> fin = competicion.finEn(evento);
        String estado = fin.isPresent() ? "FINALIZADO" : largadas.isEmpty() ? "PROGRAMADO" : "EN_CURSO";
        Instant inicio = largadas.stream().map(Largada::horaLargada).min(Instant::compareTo).orElse(null);
        return new Competicion(evento, estado, inicio, fin.orElse(null), largadas, Instant.now());
    }

    @Transactional(readOnly = true)
    public List<GrupoCarrera> grupos() {
        String evento = evento();
        List<Largada> largadas = competicion.largadas(evento);
        var preparados = competicion.preparados(evento);
        return competicion.gruposConNadadores(evento).stream()
                .map(c -> new GrupoCarrera(c.distanciaId(), c.modalidadId(), c.nadadores(),
                        largadas.stream()
                                .filter(l -> l.distanciaId().equals(c.distanciaId())
                                        && l.modalidadId().equals(c.modalidadId()))
                                .findFirst().orElse(null),
                        rutaValida(evento, c.distanciaId()),
                        preparados.stream().anyMatch(p -> p.distanciaId().equals(c.distanciaId())
                                && p.modalidadId().equals(c.modalidadId()))))
                .toList();
    }

    @Transactional
    public Largada largar(String distanciaId, String modalidadId, String usuarioId) {
        String evento = evento();
        if (!competicion.distanciaExiste(evento, distanciaId) || !competicion.modalidadExiste(evento, modalidadId)) {
            throw ApiException.noEncontrado("La distancia o la modalidad no existe.");
        }
        if (competicion.finEn(evento).isPresent()) {
            throw new ApiException(CodigoError.COMPETICION_FINALIZADA, "La competencia ya finalizó.");
        }
        if (competicion.largadaExiste(evento, distanciaId, modalidadId)) {
            throw new ApiException(CodigoError.LARGADA_YA_REGISTRADA, "Este grupo ya se largó.");
        }
        if (!rutaValida(evento, distanciaId)) {
            throw new ApiException(CodigoError.RUTA_NO_CONFIGURADA,
                    "La distancia no tiene una ruta válida asignada.");
        }
        boolean hayNadadores = competicion.gruposConNadadores(evento).stream()
                .anyMatch(c -> c.distanciaId().equals(distanciaId) && c.modalidadId().equals(modalidadId));
        if (!hayNadadores) {
            throw new ApiException(CodigoError.GRUPO_SIN_NADADORES, "No hay nadadores con GPS en este grupo.");
        }
        var largada = new Largada(distanciaId, modalidadId, Instant.now(), usuarioId);
        if (!competicion.insertarLargada(Ids.nuevo("LA"), evento, largada)) {
            throw new ApiException(CodigoError.LARGADA_YA_REGISTRADA, "Este grupo ya se largó.");
        }
        competicion.quitarPreparacion(evento, distanciaId, modalidadId);
        supervision.iniciarGrupo(evento, distanciaId, modalidadId, largada.horaLargada());
        return largada;
    }

    /** Pre-inicio: deja a los nadadores del grupo visibles en la salida antes de largar. */
    @Transactional
    public void preparar(String distanciaId, String modalidadId, String usuarioId) {
        String evento = evento();
        if (competicion.finEn(evento).isPresent()) {
            throw new ApiException(CodigoError.COMPETICION_FINALIZADA, "La competencia ya finalizó.");
        }
        if (competicion.largadaExiste(evento, distanciaId, modalidadId)) {
            throw new ApiException(CodigoError.LARGADA_YA_REGISTRADA, "Ese grupo ya largó.");
        }
        GrupoCarrera grupo = grupos().stream()
                .filter(g -> g.distanciaId().equals(distanciaId) && g.modalidadId().equals(modalidadId))
                .findFirst()
                .orElseThrow(() -> new ApiException(CodigoError.GRUPO_SIN_NADADORES,
                        "Ese grupo no tiene participantes aprobados con GPS asignado."));
        if (grupo.nadadores() == 0) {
            throw new ApiException(CodigoError.GRUPO_SIN_NADADORES,
                    "Ese grupo no tiene participantes aprobados con GPS asignado.");
        }
        if (!grupo.rutaConfigurada()) {
            throw new ApiException(CodigoError.RUTA_NO_CONFIGURADA,
                    "Esa distancia no tiene una ruta válida: configúrala antes de preparar.", "distanciaId");
        }
        competicion.preparar(evento, distanciaId, modalidadId, Instant.now(), usuarioId);
    }

    @Transactional
    public void deshacerPreparacion(String distanciaId, String modalidadId) {
        competicion.quitarPreparacion(evento(), distanciaId, modalidadId);
    }

    @Transactional
    public Competicion reiniciar() {
        String evento = evento();
        supervision.reiniciar();
        competicion.reiniciar(evento);
        return estado();
    }

    @Transactional
    public Competicion finalizar() {
        String evento = evento();
        if (competicion.finEn(evento).isPresent()) {
            throw new ApiException(CodigoError.COMPETICION_FINALIZADA, "La competencia ya estaba finalizada.");
        }
        competicion.finalizar(evento, Instant.now());
        return estado();
    }

    /** Una distancia está lista si tiene asignada una ruta con longitud y al menos una vuelta. */
    private boolean rutaValida(String evento, String distanciaId) {
        Optional<AsignacionRuta> asignacion = rutas.asignacionDe(distanciaId);
        if (asignacion.isEmpty() || asignacion.get().vueltas() < 1) return false;
        return rutas.buscar(evento, asignacion.get().rutaId())
                .map(r -> r.longitudM() > 0 && r.trazado().size() >= 2 && Geo.longitudRutaM(r.trazado(), r.cerrada()) > 0)
                .orElse(false);
    }

    private String evento() {
        return eventos.vigente().getId();
    }
}
