package pe.simco.aqua.dto;

public record ConfiguracionCupoDto(String id, String eventoId, String distanciaId, String modalidadId,
                                   String categoriaId, int cupoMaximo) { }
