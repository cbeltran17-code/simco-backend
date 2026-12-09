package pe.simco.aqua.dto;

import pe.simco.aqua.domain.EstadoInscripcion;

public record CandidatoGpsDto(ParticipanteDto participante, String numeroInscripcion,
        EstadoInscripcion estadoInscripcion, boolean asignable, String motivoNoAsignable,
        AsignacionDto asignacion, DispositivoGpsDto dispositivo) { }
