package pe.simco.aqua.dto;

import java.time.LocalDate;

public record EventoDto(String id, String nombre, LocalDate fecha, String lugar, String descripcion,
                        int edadMinima, boolean activo) { }
