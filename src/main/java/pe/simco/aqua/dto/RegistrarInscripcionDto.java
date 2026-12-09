package pe.simco.aqua.dto;

public record RegistrarInscripcionDto(DatosParticipanteDto participante, String distanciaId,
                                      String modalidadId, Boolean aceptaTerminos) { }
