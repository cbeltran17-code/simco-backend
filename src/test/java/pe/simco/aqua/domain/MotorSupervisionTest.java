package pe.simco.aqua.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import pe.simco.aqua.domain.MotorSupervision.Estado;
import pe.simco.aqua.dto.Sprint2Dto.ParametrosSupervision;

/**
 * Los saltos entre lecturas son realistas (un nadador avanza unos 4 m/s como máximo): la ventana de avance
 * del motor lo exige, así que cada escenario empieza cerca de la salida.
 */
class MotorSupervisionTest {

    // Recorrido de una línea de ~1,1 km de oeste a este, una vuelta.
    private static final Coordenada A = new Coordenada(-11.800, -75.500);
    private static final Coordenada B = new Coordenada(-11.800, -75.490);
    private static final Curso CURSO = Curso.construir(List.of(A, B), false, 1, List.of(
            new Curso.Control("s", "Salida", "SALIDA", A, 20),
            new Curso.Control("m", "Meta", "META", B, 20)));
    private static final ParametrosSupervision P = new ParametrosSupervision("E", 50, 3, 40, 60, 6, 30, 0.5, 180, 5);
    private static final Instant LARGADA = Instant.parse("2026-11-15T13:00:00Z");

    private static Instant t(int segundos) {
        return LARGADA.plusSeconds(segundos);
    }

    private static Coordenada enLinea(double fraccion) {
        return new Coordenada(A.lat(), A.lng() + (B.lng() - A.lng()) * fraccion);
    }

    private static MotorSupervision.Resultado lectura(Estado e, int seg, Coordenada pos) {
        return MotorSupervision.aplicar(e, t(seg), pos, 5.0, CURSO, P);
    }

    @Test
    void unaLecturaAtrasadaNoCambiaNada() {
        var r1 = lectura(Estado.inicial(LARGADA), 10, enLinea(0.03));
        var r2 = lectura(r1.estado(), 5, enLinea(0.5));
        assertThat(r2.estado()).isEqualTo(r1.estado());
        assertThat(r2.eventos()).isEmpty();
    }

    @Test
    void avanzaSobreLaRutaSinAlertas() {
        Estado e = Estado.inicial(LARGADA);
        for (int i = 1; i <= 9; i++) {
            var r = lectura(e, i * 30, enLinea(i * 0.1));
            assertThat(r.eventos()).isEmpty();
            e = r.estado();
        }
        assertThat(e.estado()).isEqualTo("EN_RECORRIDO");
        assertThat(e.avanceM()).isGreaterThan(900);
    }

    @Test
    void abreDesvioTrasTresLecturasFueraYLoCierraAlVolver() {
        // Fuera de la línea: ~111 m al norte, lecturas cada 10 s, cerca de la salida.
        Coordenada fuera1 = new Coordenada(-11.799, A.lng() + (B.lng() - A.lng()) * 0.04);
        Coordenada fuera2 = new Coordenada(-11.799, A.lng() + (B.lng() - A.lng()) * 0.05);
        Coordenada fuera3 = new Coordenada(-11.799, A.lng() + (B.lng() - A.lng()) * 0.05);
        Estado e = lectura(Estado.inicial(LARGADA), 10, enLinea(0.02)).estado();
        var r1 = lectura(e, 20, fuera1);
        var r2 = lectura(r1.estado(), 30, fuera2);
        var r3 = lectura(r2.estado(), 40, fuera3);
        assertThat(r1.eventos()).isEmpty();
        assertThat(r2.eventos()).isEmpty();
        assertThat(r3.eventos()).hasSize(1);
        assertThat(r3.eventos().get(0).abre()).isTrue();
        assertThat(r3.eventos().get(0).tipo()).isEqualTo("DESVIO");
        assertThat(r3.eventos().get(0).desde()).isEqualTo(t(20));
        assertThat(r3.estado().estado()).isEqualTo("DESVIADO");

        var r4 = lectura(r3.estado(), 50, enLinea(0.06));
        assertThat(r4.eventos()).hasSize(1);
        assertThat(r4.eventos().get(0).abre()).isFalse();
        assertThat(r4.estado().estado()).isEqualTo("EN_RECORRIDO");
    }

    @Test
    void detencionSeAbreDespuesDeMasDeSesentaSegundosQuieto() {
        Coordenada quieto = enLinea(0.03);
        Estado e = lectura(Estado.inicial(LARGADA), 10, quieto).estado();
        var a = lectura(e, 40, quieto);
        var b = lectura(a.estado(), 70, quieto);
        assertThat(a.eventos()).isEmpty();
        assertThat(b.eventos()).isEmpty();
        var c = lectura(b.estado(), 81, quieto);
        assertThat(c.eventos()).hasSize(1);
        assertThat(c.eventos().get(0).tipo()).isEqualTo("DETENCION");
        assertThat(c.eventos().get(0).abre()).isTrue();
        assertThat(c.eventos().get(0).desde()).isEqualTo(t(10));
        assertThat(c.estado().estado()).isEqualTo("DETENIDO");
    }

    @Test
    void llegarALaMetaCierraTodoYLaCarreraQuedaTerminada() {
        Estado e = lectura(Estado.inicial(LARGADA), 10, A).estado();
        var fin = lectura(e, 300, B);
        assertThat(fin.estado().enMeta()).isTrue();
        assertThat(fin.estado().estado()).isEqualTo("EN_META");
        assertThat(fin.estado().metaEn()).isEqualTo(t(300));
        assertThat(fin.estado().siguiente()).isEqualTo(2);
    }

    @Test
    void sinSenalNoAbreAlertasYLaPrimeraLecturaLoRecupera() {
        Estado e = lectura(Estado.inicial(LARGADA), 10, enLinea(0.03)).estado();
        Estado perdido = MotorSupervision.marcarSinSenal(e, P, t(60));
        assertThat(perdido.estado()).isEqualTo("SIN_SENAL");
        var r = lectura(perdido, 70, enLinea(0.2));
        assertThat(r.estado().senalPerdida()).isFalse();
        assertThat(r.estado().estado()).isEqualTo("EN_RECORRIDO");
    }
}
