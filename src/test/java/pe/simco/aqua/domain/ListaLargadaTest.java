package pe.simco.aqua.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Port de core/utils/lista-largada.util.spec.ts. El filtro de aprobadas se prueba en integración. */
class ListaLargadaTest {
    private static final ListaLargada.Distancia D5 = new ListaLargada.Distancia("d5", "5 km", 5000);
    private static final ListaLargada.Distancia D1 = new ListaLargada.Distancia("d1", "1 km", 1000);
    private static final ListaLargada.Modalidad REC = new ListaLargada.Modalidad("rec", "Recreativa", "", 2);
    private static final ListaLargada.Modalidad COMP = new ListaLargada.Modalidad("comp", "Competitiva", "", 1);
    private static final ListaLargada.Categoria C20 = new ListaLargada.Categoria("c20", "20-29 años", 20, 29);
    private static final ListaLargada.Categoria C12 = new ListaLargada.Categoria("c12", "12-15 años", 12, 15);

    private static ListaLargada.Entrada entrada(int n, String apellidos, String nombres, String club,
            ListaLargada.Distancia d, ListaLargada.Modalidad m, ListaLargada.Categoria c) {
        return new ListaLargada.Entrada("i" + n, "LP26-%04d".formatted(n), "0000000" + n, apellidos, nombres,
                "FEMENINO", club, d, m, c);
    }

    private static ListaLargada.Entrada simple(int n, String apellidos, String nombres) {
        return entrada(n, apellidos, nombres, null, D1, COMP, C20);
    }

    private static List<ListaLargada.Grupo> generar(List<ListaLargada.Entrada> e) {
        return ListaLargada.generar(e, OrdenEspanol.INSTANCIA);
    }

    @Test
    void ordenaLosGrupos() {
        var grupos = generar(List.of(
                entrada(1, "A1", "X", null, D5, COMP, C20), entrada(2, "A2", "X", null, D1, REC, C20),
                entrada(3, "A3", "X", null, D1, COMP, C20), entrada(4, "A4", "X", null, D1, COMP, C12),
                entrada(5, "A5", "X", null, D5, COMP, C12)));
        assertEquals(List.of("1 km/Competitiva/12-15 años", "1 km/Competitiva/20-29 años",
                        "1 km/Recreativa/20-29 años", "5 km/Competitiva/12-15 años", "5 km/Competitiva/20-29 años"),
                grupos.stream().map(g -> g.distancia().nombre() + "/" + g.modalidad().nombre() + "/"
                        + g.categoria().nombre()).toList());
    }

    @Test
    void ordenaAlfabeticamenteSinTildesYNumera() {
        var filas = generar(List.of(simple(1, "Zegarra", "Ana"), simple(2, "Ávila", "Zoe"),
                simple(3, "Ávila", "Beto"), simple(4, "Bernal", "Carla"))).get(0).filas();
        assertEquals(List.of("Ávila Beto", "Ávila Zoe", "Bernal Carla", "Zegarra Ana"),
                filas.stream().map(f -> f.apellidos() + " " + f.nombres()).toList());
        assertEquals(List.of(1, 2, 3, 4), filas.stream().map(ListaLargada.Fila::orden).toList());
    }

    @Test
    void desempataPorNumero() {
        var filas = generar(List.of(entrada(2, "Lima", "Eva", null, D1, COMP, C20),
                entrada(1, "Lima", "Eva", "Club Tarma", D1, COMP, C20))).get(0).filas();
        assertEquals(List.of("LP26-0001", "LP26-0002"),
                filas.stream().map(ListaLargada.Fila::numeroInscripcion).toList());
        assertEquals("Club Tarma", filas.get(0).club());
        assertNull(filas.get(1).club());
    }

    @Test
    void esDeterministaYAdmiteVacio() {
        var entradas = new ArrayList<>(List.of(simple(1, "Soto", "A"), simple(2, "Rojas", "B"), simple(3, "Mena", "C")));
        var a = generar(entradas);
        Collections.reverse(entradas);
        assertEquals(a, generar(entradas));
        assertTrue(generar(List.of()).isEmpty());
    }
}
