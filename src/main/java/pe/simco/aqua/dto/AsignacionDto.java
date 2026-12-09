package pe.simco.aqua.dto;

import java.time.LocalDate;

public record AsignacionDto(String id, String participanteId, String dispositivoId, String eventoId,
                            LocalDate fechaAsignacion, boolean activa) { }
