package pe.simco.aqua.domain;

import static org.junit.jupiter.api.Assertions.*;
import static pe.simco.aqua.domain.ReglasRecibo.Error.*;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Port de core/utils/recibo.util.spec.ts y detección por contenido. */
class ReglasReciboTest {
    @Test
    void tiposYTamanos() {
        for (String tipo : new String[] {"image/jpeg", "image/png", "image/webp", "application/pdf"}) {
            assertNull(ReglasRecibo.validar(tipo, 1024), tipo);
        }
        assertEquals(RECIBO_TIPO_INVALIDO, ReglasRecibo.validar("image/svg+xml", 1024));
        assertEquals(RECIBO_TIPO_INVALIDO, ReglasRecibo.validar("text/html", 1024));
        assertEquals(RECIBO_TIPO_INVALIDO, ReglasRecibo.validar("", 1024));
        assertNull(ReglasRecibo.validar("application/pdf", ReglasRecibo.TAMANO_MAXIMO_BYTES));
        assertEquals(RECIBO_TAMANO_EXCEDIDO,
                ReglasRecibo.validar("application/pdf", ReglasRecibo.TAMANO_MAXIMO_BYTES + 1));
        assertEquals(RECIBO_VACIO, ReglasRecibo.validar("image/png", 0));
    }

    @Test
    void formateaElTamano() {
        assertEquals("512 B", ReglasRecibo.formatearTamano(512));
        assertEquals("2 KB", ReglasRecibo.formatearTamano(2048));
        assertEquals("3.0 MB", ReglasRecibo.formatearTamano(3 * 1024 * 1024));
    }

    @Test
    void detectaPorContenido() {
        assertEquals("application/pdf", ReglasRecibo.detectarTipo("%PDF-1.7".getBytes(StandardCharsets.US_ASCII)));
        assertEquals("image/jpeg", ReglasRecibo.detectarTipo(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}));
        assertEquals("image/png",
                ReglasRecibo.detectarTipo(new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10}));
        assertEquals("image/webp",
                ReglasRecibo.detectarTipo("RIFF0000WEBP".getBytes(StandardCharsets.US_ASCII)));
        assertNull(ReglasRecibo.detectarTipo("<svg/>".getBytes(StandardCharsets.US_ASCII)));
        assertNull(ReglasRecibo.detectarTipo(new byte[0]));
    }
}
