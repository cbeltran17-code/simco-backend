package pe.simco.aqua.dto;

public record CupoEstadoDto(String configuracionId, String distanciaId, String modalidadId, String categoriaId,
                            int cupoMaximo, int ocupados, int disponibles) { }
