package pe.simco.aqua.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Port de core/utils/fecha.util.ts. */
public final class Fechas {
    private static final List<String> MESES = List.of("enero", "febrero", "marzo", "abril", "mayo", "junio",
            "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre");

    private Fechas() { }

    public static String formatearLarga(String iso) {
        return Clasificador.parseFecha(iso)
                .map(f -> f.getDayOfMonth() + " de " + MESES.get(f.getMonthValue() - 1) + " de " + f.getYear())
                .orElse(iso);
    }

    public static Long diasHasta(String iso, LocalDate hoy) {
        return Clasificador.parseFecha(iso).map(f -> ChronoUnit.DAYS.between(hoy, f)).orElse(null);
    }
}
