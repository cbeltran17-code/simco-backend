package pe.simco.aqua.domain;

import static org.junit.jupiter.api.Assertions.*;
import static pe.simco.aqua.domain.ReglasCupo.Nivel.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Port de core/utils/cupo.util.spec.ts. */
class ReglasCupoTest {
    private static ReglasCupo.Cupo cupo(String id, String d, String m, String c, int maximo, int ocupados) {
        return new ReglasCupo.Cupo(id, d, m, c, maximo, ocupados, Math.max(maximo - ocupados, 0));
    }

    private static ReglasCupo.Cupo cupo(int maximo, int ocupados) {
        return cupo("x", "d", "m", "c", maximo, ocupados);
    }

    private static ReglasCupo.Nivel nivel(int maximo, int ocupados) {
        return ReglasCupo.nivel(Math.max(maximo - ocupados, 0), maximo);
    }

    @Test
    void niveles() {
        assertEquals(COMPLETO, nivel(10, 10));
        assertEquals(ULTIMAS, nivel(10, 9));
        assertEquals(ULTIMAS, nivel(10, 7));
        assertEquals(DISPONIBLE, nivel(10, 6));
        assertEquals(DISPONIBLE, nivel(100, 0));
        assertEquals(DISPONIBLE, nivel(2, 0));
        assertEquals(DISPONIBLE, nivel(3, 0));
        assertEquals(ULTIMAS, nivel(2, 1));
        assertEquals(ULTIMAS, nivel(4, 1));
        assertEquals(COMPLETO, ReglasCupo.nivel(-1, 2));
    }

    @Test
    void porcentaje() {
        assertEquals(75, ReglasCupo.porcentajeOcupado(3, 4));
        assertEquals(33, ReglasCupo.porcentajeOcupado(1, 3));
        assertEquals(100, ReglasCupo.porcentajeOcupado(5, 2));
        assertEquals(100, ReglasCupo.porcentajeOcupado(0, 0));
    }

    @Test
    void ordenaYOmiteLasSinCatalogo() {
        var metros = Map.of("d5", 5000, "d1", 1000);
        var orden = Map.of("rec", 2, "comp", 1);
        var edad = Map.of("c20", 20, "c12", 12);
        var filas = ReglasCupo.ordenar(List.of(
                cupo("d5|comp|c12", "d5", "comp", "c12", 10, 0), cupo("d1|rec|c12", "d1", "rec", "c12", 10, 0),
                cupo("d1|comp|c20", "d1", "comp", "c20", 10, 0), cupo("d1|comp|c12", "d1", "comp", "c12", 10, 0),
                cupo("sin", "d9", "comp", "c12", 10, 0), cupo("sin2", "d1", "x", "c12", 10, 0)),
                metros, orden, edad);
        assertEquals(List.of("d1|comp|c12", "d1|comp|c20", "d1|rec|c12", "d5|comp|c12"),
                filas.stream().map(ReglasCupo.Cupo::configuracionId).toList());
    }

    @Test
    void resumen() {
        assertEquals(new ReglasCupo.Resumen(4, 22, 13, 2, 1),
                ReglasCupo.resumir(List.of(cupo(10, 2), cupo(4, 3), cupo(2, 2), cupo(6, 6))));
        assertEquals(new ReglasCupo.Resumen(0, 0, 0, 0, 0), ReglasCupo.resumir(List.of()));
    }
}
