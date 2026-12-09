package pe.simco.aqua.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Port de core/utils/categoria.util.spec.ts. */
class ClasificadorTest {
    private static final List<Clasificador.Rango> CATEGORIAS = List.of(
            new Clasificador.Rango("c1", 12, 15), new Clasificador.Rango("c2", 16, 19),
            new Clasificador.Rango("c3", 20, 29), new Clasificador.Rango("c4", 30, 39),
            new Clasificador.Rango("c5", 40, 49), new Clasificador.Rango("c6", 50, 59),
            new Clasificador.Rango("c7", 60, 69), new Clasificador.Rango("c8", 70, null));
    private static final String EVENTO = "2026-11-15";

    private static Clasificador.Resultado clasificar(String nacimiento, String evento) {
        return Clasificador.clasificar(nacimiento, evento, CATEGORIAS, 12);
    }

    @Test
    void aceptaFechasReales() {
        assertTrue(Clasificador.parseFecha(EVENTO).isPresent());
        assertTrue(Clasificador.parseFecha("2008-02-29").isPresent());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "2026-1-1", "15/11/2026", "2026-02-30", "2027-02-29", "2026-13-01",
            "2026-00-10", "2026-04-31"})
    void rechazaFechasImposibles(String mala) {
        assertTrue(Clasificador.parseFecha(mala).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"2000-11-16,2026-11-15,25", "2000-11-15,2026-11-15,26", "2000-11-14,2026-11-15,26",
            "2008-02-29,2026-02-28,17", "2008-02-29,2026-03-01,18", "2008-02-29,2028-02-29,20"})
    void calculaLaEdadCumplida(String nacimiento, String referencia, int edad) {
        assertEquals(edad, Clasificador.calcularEdad(nacimiento, referencia));
    }

    @Test
    void edadConDatosRaros() {
        assertNull(Clasificador.calcularEdad("2026-02-30", EVENTO));
        assertNull(Clasificador.calcularEdad("2000-01-01", "no-es-fecha"));
        assertTrue(Clasificador.calcularEdad("2027-01-01", EVENTO) < 0);
    }

    @ParameterizedTest
    @CsvSource({"12,c1", "15,c1", "16,c2", "19,c2", "20,c3", "29,c3", "30,c4", "39,c4", "40,c5", "49,c5",
            "50,c6", "59,c6", "60,c7", "69,c7", "70,c8", "99,c8"})
    void cubreLosBordes(int edad, String id) {
        assertEquals(id, Clasificador.categoriaParaEdad(CATEGORIAS, edad).orElseThrow().id());
    }

    @Test
    void onceAniosNoTieneCategoria() {
        assertTrue(Clasificador.categoriaParaEdad(CATEGORIAS, 11).isEmpty());
        var r = clasificar("2014-11-16", EVENTO);
        assertEquals(Clasificador.Error.EDAD_MINIMA, r.error());
        assertEquals(11, r.edad());
    }

    @ParameterizedTest
    @CsvSource({"2014-11-15,2026-11-15,c1", "2010-11-16,2026-11-15,c1", "2010-11-15,2026-11-15,c2",
            "2006-11-16,2026-11-15,c2", "2006-11-15,2026-11-15,c3", "1956-11-16,2026-11-15,c7",
            "1956-11-15,2026-11-15,c8", "2010-12-01,2026-11-15,c1", "2010-12-01,2026-12-01,c2"})
    void categoriaALaFechaDelEvento(String nacimiento, String evento, String id) {
        assertEquals(id, clasificar(nacimiento, evento).categoria().id());
    }

    @Test
    void datosInvalidos() {
        assertEquals(Clasificador.Error.EDAD_MINIMA, clasificar("2014-11-15", "2026-11-14").error());
        assertEquals(Clasificador.Error.FECHA_INVALIDA, clasificar("2010-02-30", EVENTO).error());
        assertEquals(Clasificador.Error.FECHA_INVALIDA, clasificar("", EVENTO).error());
        assertEquals(Clasificador.Error.FECHA_FUTURA, clasificar("2026-11-16", EVENTO).error());
        assertEquals(Clasificador.Error.EDAD_MAXIMA, clasificar("1900-01-01", EVENTO).error());
    }
}
