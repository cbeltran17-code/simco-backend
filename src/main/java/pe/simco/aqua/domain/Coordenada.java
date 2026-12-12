package pe.simco.aqua.domain;

/** Coordenada WGS84 en grados decimales. */
public record Coordenada(double lat, double lng) {
    public boolean valida() {
        return Math.abs(lat) <= 90 && Math.abs(lng) <= 180;
    }
}
