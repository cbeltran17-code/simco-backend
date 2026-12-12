package pe.simco.aqua.domain;

import java.util.List;

/** Proyección de una posición sobre el recorrido, dentro de una ventana de avance (regla 3). */
public final class Proyeccion {

    /** @param avanceM distancia recorrida sobre el trazado hasta el punto más cercano; @param distanciaM a ese punto */
    public record Resultado(double avanceM, double distanciaM) { }

    private static final double METROS_POR_GRADO = 111_320;

    private Proyeccion() { }

    public static Resultado proyectar(Coordenada p, Curso c, double desdeM, double hastaM) {
        List<Coordenada> rec = c.recorrido();
        double[] acum = c.acumuladoM();
        double cos = Math.cos(Math.toRadians(p.lat()));
        Resultado mejor = null;
        for (int i = 0; i + 1 < rec.size(); i++) {
            double a0 = acum[i];
            double a1 = acum[i + 1];
            if (a1 < desdeM || a0 > hastaM) continue;
            double ax = (rec.get(i).lng() - p.lng()) * METROS_POR_GRADO * cos;
            double ay = (rec.get(i).lat() - p.lat()) * METROS_POR_GRADO;
            double dx = (rec.get(i + 1).lng() - p.lng()) * METROS_POR_GRADO * cos - ax;
            double dy = (rec.get(i + 1).lat() - p.lat()) * METROS_POR_GRADO - ay;
            double len2 = dx * dx + dy * dy;
            double seg = a1 - a0;
            double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, -(ax * dx + ay * dy) / len2));
            // Se recorta el avance a la ventana: el punto más cercano dentro de ella.
            double along = Math.max(Math.max(a0, desdeM), Math.min(a0 + t * seg, Math.min(a1, hastaM)));
            double tt = seg == 0 ? 0 : (along - a0) / seg;
            double qx = ax + tt * dx;
            double qy = ay + tt * dy;
            double d = Math.hypot(qx, qy);
            if (mejor == null || d < mejor.distanciaM() - 1e-9
                    || (Math.abs(d - mejor.distanciaM()) <= 1e-9 && along < mejor.avanceM())) {
                mejor = new Resultado(along, d);
            }
        }
        if (mejor != null) return mejor;
        // La ventana cae fuera del trazado: se mide al vértice más cercano.
        double mejorD = Double.MAX_VALUE;
        for (Coordenada v : rec) {
            mejorD = Math.min(mejorD, Geo.distanciaM(p, v));
        }
        double inicio = Math.max(0, Math.min(desdeM, c.longitudM()));
        return new Resultado(inicio, rec.isEmpty() ? 0 : mejorD);
    }
}
