package pe.simco.aqua.domain;

import java.util.*;

/** Port de core/utils/lista-largada.util.ts. La collation se inyecta (en producción, ICU "es"). */
public final class ListaLargada {

    public record Distancia(String id, String nombre, int metros) { }
    public record Modalidad(String id, String nombre, String descripcion, int orden) { }
    public record Categoria(String id, String nombre, int edadMin, Integer edadMax) { }

    /** Una inscripción APROBADA ya unida con su participante y catálogos. */
    public record Entrada(String inscripcionId, String numeroInscripcion, String dni, String apellidos,
                          String nombres, String genero, String club,
                          Distancia distancia, Modalidad modalidad, Categoria categoria) { }

    public record Fila(int orden, String inscripcionId, String numeroInscripcion, String dni,
                       String apellidos, String nombres, String genero, String club) { }

    public record Grupo(Distancia distancia, Modalidad modalidad, Categoria categoria, List<Fila> filas) { }

    private ListaLargada() { }

    public static List<Grupo> generar(List<Entrada> aprobadas, Comparator<String> alfabetico) {
        Map<String, List<Entrada>> grupos = new LinkedHashMap<>();
        for (Entrada e : aprobadas) {
            grupos.computeIfAbsent(e.distancia().id() + "|" + e.modalidad().id() + "|" + e.categoria().id(),
                    k -> new ArrayList<>()).add(e);
        }
        Comparator<Entrada> dentro = Comparator.comparing(Entrada::apellidos, alfabetico)
                .thenComparing(Entrada::nombres, alfabetico)
                .thenComparing(Entrada::numeroInscripcion);
        return grupos.values().stream().map(lista -> {
            lista.sort(dentro);
            List<Fila> filas = new ArrayList<>();
            for (Entrada e : lista) {
                filas.add(new Fila(filas.size() + 1, e.inscripcionId(), e.numeroInscripcion(), e.dni(),
                        e.apellidos(), e.nombres(), e.genero(), e.club()));
            }
            Entrada primera = lista.get(0);
            return new Grupo(primera.distancia(), primera.modalidad(), primera.categoria(), filas);
        }).sorted(Comparator.<Grupo>comparingInt(g -> g.distancia().metros())
                .thenComparingInt(g -> g.modalidad().orden())
                .thenComparingInt(g -> g.categoria().edadMin()))
          .toList();
    }
}
