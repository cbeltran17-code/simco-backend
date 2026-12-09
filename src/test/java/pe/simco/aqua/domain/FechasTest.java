package pe.simco.aqua.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Port de core/utils/fecha.util.spec.ts. */
class FechasTest {
    @Test
    void fechaLarga() {
        assertEquals("15 de noviembre de 2026", Fechas.formatearLarga("2026-11-15"));
        assertEquals("1 de enero de 2026", Fechas.formatearLarga("2026-01-01"));
        assertEquals("no-es-fecha", Fechas.formatearLarga("no-es-fecha"));
    }

    @Test
    void diasHastaElEvento() {
        assertEquals(5, Fechas.diasHasta("2026-11-15", LocalDate.of(2026, 11, 10)));
        assertEquals(0, Fechas.diasHasta("2026-11-15", LocalDate.of(2026, 11, 15)));
        assertEquals(-1, Fechas.diasHasta("2026-11-15", LocalDate.of(2026, 11, 16)));
        assertEquals(318, Fechas.diasHasta("2026-11-15", LocalDate.of(2026, 1, 1)));
        assertNull(Fechas.diasHasta("2026-13-40", LocalDate.of(2026, 1, 1)));
    }
}
