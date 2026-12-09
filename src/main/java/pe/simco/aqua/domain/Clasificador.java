package pe.simco.aqua.domain;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** Port de core/utils/categoria.util.ts: edad y categoría a la fecha del evento. */
public final class Clasificador {
    public static final int EDAD_MAXIMA_VALIDA = 100;
    private static final Pattern ISO = Pattern.compile("(\\d{4})-(\\d{2})-(\\d{2})");

    public enum Error { FECHA_INVALIDA, FECHA_FUTURA, EDAD_MINIMA, EDAD_MAXIMA, SIN_CATEGORIA }

    public record Rango(String id, int edadMin, Integer edadMax) { }

    /** error es null cuando la clasificación es correcta. */
    public record Resultado(Error error, Integer edad, Rango categoria) {
        public boolean ok() { return error == null; }
    }

    private Clasificador() { }

    public static Optional<LocalDate> parseFecha(String iso) {
        if (iso == null) return Optional.empty();
        var m = ISO.matcher(iso);
        if (!m.matches()) return Optional.empty();
        try {
            return Optional.of(LocalDate.of(Integer.parseInt(m.group(1)),
                    Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))));
        } catch (DateTimeException e) {
            return Optional.empty();
        }
    }

    /** Quien nació un 29-feb cumple el 1-mar en años no bisiestos. */
    public static Integer calcularEdad(String nacimiento, String referencia) {
        var nac = parseFecha(nacimiento);
        var ref = parseFecha(referencia);
        if (nac.isEmpty() || ref.isEmpty()) return null;
        LocalDate n = nac.get(), r = ref.get();
        boolean aunNoCumple = r.getMonthValue() < n.getMonthValue()
                || (r.getMonthValue() == n.getMonthValue() && r.getDayOfMonth() < n.getDayOfMonth());
        return r.getYear() - n.getYear() - (aunNoCumple ? 1 : 0);
    }

    public static Optional<Rango> categoriaParaEdad(List<Rango> categorias, int edad) {
        return categorias.stream()
                .filter(c -> edad >= c.edadMin() && (c.edadMax() == null || edad <= c.edadMax()))
                .findFirst();
    }

    public static Resultado clasificar(String nacimiento, String fechaEvento, List<Rango> categorias, int edadMinima) {
        Integer edad = calcularEdad(nacimiento, fechaEvento);
        if (edad == null) return new Resultado(Error.FECHA_INVALIDA, null, null);
        if (edad < 0) return new Resultado(Error.FECHA_FUTURA, null, null);
        if (edad < edadMinima) return new Resultado(Error.EDAD_MINIMA, edad, null);
        if (edad > EDAD_MAXIMA_VALIDA) return new Resultado(Error.EDAD_MAXIMA, edad, null);
        return categoriaParaEdad(categorias, edad)
                .map(c -> new Resultado(null, edad, c))
                .orElseGet(() -> new Resultado(Error.SIN_CATEGORIA, edad, null));
    }

    public static String mensaje(Error error, int edadMinima) {
        return switch (error) {
            case FECHA_INVALIDA -> "Ingresa una fecha de nacimiento válida.";
            case FECHA_FUTURA -> "La fecha de nacimiento es posterior a la fecha del evento.";
            case EDAD_MINIMA -> "La edad mínima para participar es de " + edadMinima + " años cumplidos a la fecha del evento.";
            case EDAD_MAXIMA -> "Revisa la fecha de nacimiento: la edad calculada no es válida.";
            case SIN_CATEGORIA -> "No existe una categoría para la edad calculada.";
        };
    }
}
