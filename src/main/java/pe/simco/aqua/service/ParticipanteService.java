package pe.simco.aqua.service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.simco.aqua.domain.OrdenEspanol;
import pe.simco.aqua.dto.*;
import pe.simco.aqua.dto.ParticipanteDetalleDto.Resumen;
import pe.simco.aqua.entity.Participante;
import pe.simco.aqua.exception.ApiException;
import pe.simco.aqua.mapper.Mapper;
import pe.simco.aqua.repository.*;

@Service
@Transactional(readOnly = true)
public class ParticipanteService {
    private final EventoService eventos;
    private final ParticipanteRepository participantes;
    private final InscripcionRepository inscripciones;
    private final ClubRepository clubes;
    private final InscripcionVista vista;
    private final InscripcionService inscripcionService;

    public ParticipanteService(EventoService eventos, ParticipanteRepository participantes,
            InscripcionRepository inscripciones, ClubRepository clubes, InscripcionVista vista,
            InscripcionService inscripcionService) {
        this.eventos = eventos;
        this.participantes = participantes;
        this.inscripciones = inscripciones;
        this.clubes = clubes;
        this.vista = vista;
        this.inscripcionService = inscripcionService;
    }

    public List<ParticipanteDetalleDto> listar() {
        String eventoId = eventos.vigente().getId();
        var porParticipante = vista.detalles(eventoId, inscripciones.findByEventoId(eventoId)).stream()
                .collect(Collectors.toMap(InscripcionDetalleDto::participanteId, d -> d));
        return participantes.findByEventoId(eventoId).stream()
                .sorted(Comparator.comparing(Participante::getApellidos, OrdenEspanol.INSTANCIA)
                        .thenComparing(Participante::getNombres, OrdenEspanol.INSTANCIA))
                .map(p -> detalle(p, porParticipante.get(p.getId())))
                .toList();
    }

    public ParticipanteDetalleDto obtener(String id) {
        Participante p = exigir(id);
        return detalle(p, inscripciones.findByParticipanteId(id).map(vista::detalle).orElse(null));
    }

    @Transactional
    public ParticipanteDto actualizar(String id, DatosParticipanteDto datos) {
        inscripcionService.actualizarParticipante(exigir(id), datos);
        return Mapper.dto(exigir(id));
    }

    private Participante exigir(String id) {
        return participantes.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("Participante no encontrado."));
    }

    private ParticipanteDetalleDto detalle(Participante p, InscripcionDetalleDto i) {
        ClubDto club = p.getClubId() == null ? null : Mapper.dto(clubes.findById(p.getClubId()).orElse(null));
        Resumen resumen = i == null ? null : new Resumen(i.id(), i.numeroInscripcion(), i.estado(), i.distancia(),
                i.modalidad(), i.categoria());
        return new ParticipanteDetalleDto(p.getId(), p.getDni(), p.getNombres(), p.getApellidos(),
                p.getFechaNacimiento(), p.getGenero(), p.getEmail(), p.getTelefono(), p.getClubId(),
                p.getTallaCamiseta(), p.getNacionalidad(), club, resumen);
    }
}
