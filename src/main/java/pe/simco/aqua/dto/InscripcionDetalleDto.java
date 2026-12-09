package pe.simco.aqua.dto;

import java.time.Instant;
import pe.simco.aqua.domain.EstadoInscripcion;

public record InscripcionDetalleDto(String id, String numeroInscripcion, String participanteId, String eventoId,
        String distanciaId, String modalidadId, String categoriaId, EstadoInscripcion estado, String motivoRechazo,
        ReciboPagoDto reciboPago, Instant fechaInscripcion, Instant fechaRevision, String revisadoPorId,
        ParticipanteDto participante, ClubDto club, DistanciaDto distancia, ModalidadDto modalidad,
        CategoriaDto categoria) { }
