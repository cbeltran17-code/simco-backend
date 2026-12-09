package pe.simco.aqua.domain;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Port de core/utils/cupo.util.ts. */
public final class ReglasCupo {
    public static final int UMBRAL_ULTIMAS_PLAZAS = 3;

    public enum Nivel { DISPONIBLE, ULTIMAS, COMPLETO }

    public record Cupo(String configuracionId, String distanciaId, String modalidadId, String categoriaId,
                       int cupoMaximo, int ocupados, int disponibles) { }

    public record Resumen(int combinaciones, int cupoTotal, int ocupados, int completas, int ultimasPlazas) { }

    private ReglasCupo() { }

    public static Nivel nivel(int disponibles, int cupoMaximo) {
        if (disponibles <= 0) return Nivel.COMPLETO;
        return disponibles <= UMBRAL_ULTIMAS_PLAZAS && disponibles < cupoMaximo ? Nivel.ULTIMAS : Nivel.DISPONIBLE;
    }

    public static int porcentajeOcupado(int ocupados, int cupoMaximo) {
        if (cupoMaximo <= 0) return 100;
        return (int) Math.min(100, Math.round(ocupados * 100.0 / cupoMaximo));
    }

    /** Ordena por metros, orden de modalidad y edad mínima; omite combinaciones sin catálogo. */
    public static List<Cupo> ordenar(List<Cupo> cupos, Map<String, Integer> metros,
                                     Map<String, Integer> ordenModalidad, Map<String, Integer> edadMin) {
        return cupos.stream()
                .filter(c -> Objects.nonNull(metros.get(c.distanciaId()))
                        && Objects.nonNull(ordenModalidad.get(c.modalidadId()))
                        && Objects.nonNull(edadMin.get(c.categoriaId())))
                .sorted(Comparator.<Cupo>comparingInt(c -> metros.get(c.distanciaId()))
                        .thenComparingInt(c -> ordenModalidad.get(c.modalidadId()))
                        .thenComparingInt(c -> edadMin.get(c.categoriaId())))
                .toList();
    }

    public static Resumen resumir(List<Cupo> cupos) {
        return new Resumen(cupos.size(),
                cupos.stream().mapToInt(Cupo::cupoMaximo).sum(),
                cupos.stream().mapToInt(Cupo::ocupados).sum(),
                (int) cupos.stream().filter(c -> nivel(c.disponibles(), c.cupoMaximo()) == Nivel.COMPLETO).count(),
                (int) cupos.stream().filter(c -> nivel(c.disponibles(), c.cupoMaximo()) == Nivel.ULTIMAS).count());
    }
}
