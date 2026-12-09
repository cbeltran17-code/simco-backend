package pe.simco.aqua.domain;

import java.util.Locale;
import java.util.Set;

/** Port de core/utils/recibo.util.ts, más la detección del tipo por contenido. */
public final class ReglasRecibo {
    public static final long TAMANO_MAXIMO_BYTES = 5L * 1024 * 1024;
    public static final Set<String> TIPOS = Set.of("image/jpeg", "image/png", "image/webp", "application/pdf");

    public enum Error { RECIBO_TIPO_INVALIDO, RECIBO_TAMANO_EXCEDIDO, RECIBO_VACIO }

    private ReglasRecibo() { }

    public static Error validar(String tipo, long tamano) {
        if (tipo == null || !TIPOS.contains(tipo)) return Error.RECIBO_TIPO_INVALIDO;
        if (tamano == 0) return Error.RECIBO_VACIO;
        if (tamano > TAMANO_MAXIMO_BYTES) return Error.RECIBO_TAMANO_EXCEDIDO;
        return null;
    }

    /** Magic bytes. Devuelve null si el contenido no es de un tipo admitido. */
    public static String detectarTipo(byte[] b) {
        if (empieza(b, 0, 0xFF, 0xD8, 0xFF)) return "image/jpeg";
        if (empieza(b, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) return "image/png";
        if (empieza(b, 0, 'R', 'I', 'F', 'F') && empieza(b, 8, 'W', 'E', 'B', 'P')) return "image/webp";
        if (empieza(b, 0, '%', 'P', 'D', 'F', '-')) return "application/pdf";
        return null;
    }

    private static boolean empieza(byte[] b, int desde, int... firma) {
        if (b == null || b.length < desde + firma.length) return false;
        for (int i = 0; i < firma.length; i++) {
            if ((b[desde + i] & 0xFF) != firma[i]) return false;
        }
        return true;
    }

    public static String mensaje(Error error) {
        return switch (error) {
            case RECIBO_TIPO_INVALIDO -> "Formato no permitido. Adjunta una imagen JPG, PNG o WEBP, o un archivo PDF.";
            case RECIBO_TAMANO_EXCEDIDO -> "El archivo supera el máximo de 5 MB. Reduce su tamaño e inténtalo de nuevo.";
            case RECIBO_VACIO -> "El archivo está vacío. Selecciona otro.";
        };
    }

    public static String formatearTamano(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.ROOT, "%.0f KB", bytes / 1024.0);
        return String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024));
    }
}
