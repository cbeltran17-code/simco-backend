package pe.simco.aqua.domain;

import java.util.List;

/** Cálculos geográficos puros (haversine). Mismas reglas que el frontend (geo.util.ts). */
public final class Geo {
    private static final double RADIO_TIERRA_M = 6_371_008.8;

    private Geo() { }

    public static double distanciaM(Coordenada a, Coordenada b) {
        double dLat = Math.toRadians(b.lat() - a.lat());
        double dLng = Math.toRadians(b.lng() - a.lng());
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(a.lat())) * Math.cos(Math.toRadians(b.lat()))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * RADIO_TIERRA_M * Math.asin(Math.min(1, Math.sqrt(h)));
    }

    /** Longitud de UNA vuelta. Si la ruta es cerrada se incluye el tramo de cierre. */
    public static double longitudRutaM(List<Coordenada> trazado, boolean cerrada) {
        double total = 0;
        for (int i = 1; i < trazado.size(); i++) {
            total += distanciaM(trazado.get(i - 1), trazado.get(i));
        }
        if (cerrada && trazado.size() > 1) {
            total += distanciaM(trazado.get(trazado.size() - 1), trazado.get(0));
        }
        return total;
    }
}
