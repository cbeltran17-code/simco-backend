package pe.simco.aqua.domain;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Optional;

/**
 * Una ubicación enviada por una app de rastreo (Traccar Client / protocolo OsmAnd).
 * latitud y longitud pueden ser nulas: la app también envía avisos sin posición.
 */
public record LecturaRastreo(String codigo, Double latitud, Double longitud, Double precision,
                             Integer bateria, Instant registradaEn) {

    /** Parámetros en la URL o formulario: id, lat, lon, timestamp, accuracy, batt. */
    public static LecturaRastreo deParametros(Map<String, String> p) {
        return new LecturaRastreo(
                Optional.ofNullable(p.get("id")).orElse(p.get("deviceid")),
                numero(p.get("lat")), numero(p.get("lon")), numero(p.get("accuracy")),
                porcentaje(numero(p.get("batt"))), instante(p.get("timestamp")));
    }

    /** JSON: {device_id, location: {timestamp, coords: {...}, battery: {level 0..1}}}. */
    public static LecturaRastreo deJson(JsonNode raiz) {
        JsonNode lugar = raiz.path("location");
        JsonNode coords = lugar.path("coords");
        Double nivel = numero(lugar.path("battery").path("level"));
        return new LecturaRastreo(
                raiz.path("device_id").asText(null),
                numero(coords.path("latitude")), numero(coords.path("longitude")),
                numero(coords.path("accuracy")),
                porcentaje(nivel == null || nivel < 0 ? null : nivel * 100),
                instante(lugar.path("timestamp").asText(null)));
    }

    private static Double numero(JsonNode n) {
        return n.isNumber() ? n.asDouble() : null;
    }

    private static Double numero(String texto) {
        if (texto == null || texto.isBlank()) return null;
        try {
            double valor = Double.parseDouble(texto);
            return Double.isFinite(valor) ? valor : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer porcentaje(Double valor) {
        return valor == null || valor < 0 || valor > 100 ? null : (int) Math.round(valor);
    }

    /** ISO 8601 o epoch en segundos o milisegundos; si no se entiende, la hora de llegada. */
    private static Instant instante(String texto) {
        if (texto == null || texto.isBlank()) return Instant.now();
        try {
            if (texto.matches("\\d{1,13}")) {
                long n = Long.parseLong(texto);
                return n > 99_999_999_999L ? Instant.ofEpochMilli(n) : Instant.ofEpochSecond(n);
            }
            return Instant.parse(texto);
        } catch (DateTimeParseException e) {
            return Instant.now();
        }
    }
}
