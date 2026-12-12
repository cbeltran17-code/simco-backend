package pe.simco.aqua.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Recorrido completo de una distancia: la ruta de una vuelta repetida {@code vueltas} veces, con sus puntos
 * de control en orden (docs/integracion-backend-sprint2.md §5.1 y §5.3, regla 7).
 *
 * @param recorrido   polilínea del recorrido completo
 * @param acumuladoM  distancia acumulada desde el inicio en cada vértice de {@code recorrido}
 * @param controles   salida, boyas y giros de cada vuelta (al revés en las vueltas pares de una línea), meta
 */
public record Curso(List<Coordenada> recorrido, double[] acumuladoM, List<Control> controles) {

    public record Control(String puntoId, String nombre, String tipo, Coordenada posicion, double radioM) { }

    public double longitudM() {
        return acumuladoM.length == 0 ? 0 : acumuladoM[acumuladoM.length - 1];
    }

    /**
     * @param trazado la ruta de UNA vuelta
     * @param cerrada si es un circuito (todas las vueltas en el mismo sentido) o una línea (ida y vuelta)
     * @param puntos  puntos de control ordenados: SALIDA primero y META último
     */
    public static Curso construir(List<Coordenada> trazado, boolean cerrada, int vueltas, List<Control> puntos) {
        List<Coordenada> rec = new ArrayList<>();
        for (int k = 1; k <= vueltas; k++) {
            List<Coordenada> vuelta = new ArrayList<>(trazado);
            if (cerrada) {
                vuelta.add(trazado.get(0));
            } else if (k % 2 == 0) {
                Collections.reverse(vuelta);
            }
            // El primer vértice de cada vuelta coincide con el último de la anterior: no se repite.
            for (int i = rec.isEmpty() ? 0 : 1; i < vuelta.size(); i++) {
                rec.add(vuelta.get(i));
            }
        }
        double[] acum = new double[rec.size()];
        for (int i = 1; i < rec.size(); i++) {
            acum[i] = acum[i - 1] + Geo.distanciaM(rec.get(i - 1), rec.get(i));
        }

        Control salida = puntos.get(0);
        Control meta = puntos.get(puntos.size() - 1);
        List<Control> medios = puntos.subList(1, puntos.size() - 1);
        List<Control> controles = new ArrayList<>();
        controles.add(salida);
        for (int k = 1; k <= vueltas; k++) {
            List<Control> orden = new ArrayList<>(medios);
            if (!cerrada && k % 2 == 0) {
                Collections.reverse(orden);
            }
            controles.addAll(orden);
        }
        // La meta queda donde termina el recorrido (en una línea de vuelta par, donde empezó).
        Coordenada fin = rec.isEmpty() ? meta.posicion() : rec.get(rec.size() - 1);
        controles.add(new Control(meta.puntoId(), meta.nombre(), meta.tipo(), fin, meta.radioM()));
        return new Curso(rec, acum, controles);
    }
}
