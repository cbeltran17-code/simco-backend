package pe.simco.aqua.service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import pe.simco.aqua.dto.*;
import pe.simco.aqua.entity.*;
import pe.simco.aqua.mapper.Mapper;
import pe.simco.aqua.repository.*;
import pe.simco.aqua.storage.FirmaUrl;

/** Arma InscripcionDetalle cargando catálogos y relacionados de una sola vez (sin N+1). */
@Component
public class InscripcionVista {
    private final ParticipanteRepository participantes;
    private final ClubRepository clubes;
    private final DistanciaRepository distancias;
    private final ModalidadRepository modalidades;
    private final CategoriaRepository categorias;
    private final ReciboRepository recibos;
    private final FirmaUrl firma;

    public InscripcionVista(ParticipanteRepository participantes, ClubRepository clubes,
            DistanciaRepository distancias, ModalidadRepository modalidades, CategoriaRepository categorias,
            ReciboRepository recibos, FirmaUrl firma) {
        this.participantes = participantes;
        this.clubes = clubes;
        this.distancias = distancias;
        this.modalidades = modalidades;
        this.categorias = categorias;
        this.recibos = recibos;
        this.firma = firma;
    }

    public InscripcionDetalleDto detalle(Inscripcion i) {
        Participante p = participantes.findById(i.getParticipanteId()).orElseThrow();
        Club club = p.getClubId() == null ? null : clubes.findById(p.getClubId()).orElse(null);
        return armar(i, p, club,
                distancias.findById(i.getDistanciaId()).orElseThrow(),
                modalidades.findById(i.getModalidadId()).orElseThrow(),
                categorias.findById(i.getCategoriaId()).orElseThrow(),
                recibos.findByInscripcionId(i.getId()).orElse(null));
    }

    public List<InscripcionDetalleDto> detalles(String eventoId, List<Inscripcion> lista) {
        var ps = porId(participantes.findByEventoId(eventoId), Participante::getId);
        var cs = porId(clubes.findByEventoId(eventoId), Club::getId);
        var ds = porId(distancias.findByEventoIdOrderByMetros(eventoId), Distancia::getId);
        var ms = porId(modalidades.findByEventoIdOrderByOrden(eventoId), Modalidad::getId);
        var ks = porId(categorias.findByEventoIdOrderByEdadMin(eventoId), Categoria::getId);
        var rs = porId(recibos.findByEventoId(eventoId), Recibo::getInscripcionId);
        return lista.stream().map(i -> {
            Participante p = ps.get(i.getParticipanteId());
            return armar(i, p, p.getClubId() == null ? null : cs.get(p.getClubId()), ds.get(i.getDistanciaId()),
                    ms.get(i.getModalidadId()), ks.get(i.getCategoriaId()), rs.get(i.getId()));
        }).toList();
    }

    private static <T> Map<String, T> porId(List<T> lista, Function<T, String> clave) {
        return lista.stream().collect(Collectors.toMap(clave, Function.identity()));
    }

    private InscripcionDetalleDto armar(Inscripcion i, Participante p, Club club, Distancia d, Modalidad m,
            Categoria c, Recibo r) {
        ReciboPagoDto recibo = r == null ? null : new ReciboPagoDto(r.getNombreArchivo(), r.getTipoMime(),
                r.getTamanoBytes(), firma.url(i.getId(), r.getClave()), r.getFechaCarga());
        return new InscripcionDetalleDto(i.getId(), i.getNumeroInscripcion(), i.getParticipanteId(), i.getEventoId(),
                i.getDistanciaId(), i.getModalidadId(), i.getCategoriaId(), i.getEstado(), i.getMotivoRechazo(),
                recibo, i.getFechaInscripcion(), i.getFechaRevision(), i.getRevisadoPorId(), Mapper.dto(p),
                Mapper.dto(club), Mapper.dto(d), Mapper.dto(m), Mapper.dto(c));
    }
}
