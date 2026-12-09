package pe.simco.aqua.dto;

import java.time.Instant;

public record PosicionDto(String dispositivo, String participante, double latitud, double longitud,
                          Double precisionMetros, Integer bateria, Instant registradaEn, String mapa) { }
