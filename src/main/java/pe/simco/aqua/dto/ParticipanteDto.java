package pe.simco.aqua.dto;

import java.time.LocalDate;

public record ParticipanteDto(String id, String dni, String nombres, String apellidos, LocalDate fechaNacimiento,
                              String genero, String email, String telefono, String clubId, String tallaCamiseta,
                              String nacionalidad) { }
