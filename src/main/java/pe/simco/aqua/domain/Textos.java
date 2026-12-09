package pe.simco.aqua.domain;

import java.text.Normalizer;
import java.util.regex.Pattern;

/** Normalización de texto igual a la de core/mock/reglas.ts. */
public final class Textos {
    private static final Pattern ESPACIOS = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern DIACRITICOS = Pattern.compile("[\\u0300-\\u036f]");

    private Textos() { }

    public static String normalizarEspacios(String s) {
        return s == null ? "" : ESPACIOS.matcher(s).replaceAll(" ").strip();
    }

    /** Sin distinguir mayúsculas, tildes ni espacios repetidos. */
    public static String normalizar(String s) {
        String nfd = Normalizer.normalize(normalizarEspacios(s), Normalizer.Form.NFD);
        return DIACRITICOS.matcher(nfd).replaceAll("").toLowerCase(java.util.Locale.ROOT);
    }
}
