package pe.simco.aqua.dto;

import java.time.Instant;

public record ReciboPagoDto(String nombreArchivo, String tipoMime, long tamanoBytes, String url, Instant fechaCarga) { }
