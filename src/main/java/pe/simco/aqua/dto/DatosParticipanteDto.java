package pe.simco.aqua.dto;

public record DatosParticipanteDto(String dni, String nombres, String apellidos, String fechaNacimiento,
                                   String genero, String email, String telefono, String tallaCamiseta,
                                   String clubId, String clubNuevo) { }
