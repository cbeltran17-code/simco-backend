package pe.simco.aqua.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import pe.simco.aqua.dto.Sprint2Dto.ParametrosSupervision;

/**
 * Supervisión de un nadador, lectura a lectura (docs/integracion-backend-sprint2.md §5.3-5.4). Lógica pura:
 * no toca la base de datos. El servicio guarda el estado y crea o cierra las alertas con los eventos que devuelve.
 */
public final class MotorSupervision {

    /** Estado persistido de un nadador. Los nombres de estado son los del contrato. */
    public record Estado(
            Instant largadaEn,
            Instant ultimaLecturaEn,
            Coordenada ultimaPos,
            Double velocidadMs,
            double avanceM,
            Double distanciaRutaM,
            int siguiente,
            String ultimoPuntoId,
            String ultimoPuntoNombre,
            String ultimoPuntoTipo,
            Instant ultimoPuntoEn,
            Instant metaEn,
            boolean enMeta,
            int lecturasFuera,
            Instant desvioDesde,
            boolean desvioAbierto,
            int inmovCount,
            double inmovLatSuma,
            double inmovLngSuma,
            Instant inmovDesde,
            boolean detencionAbierta,
            boolean senalPerdida,
            String estado) {

        public static Estado inicial(Instant largadaEn) {
            return new Estado(largadaEn, null, null, null, 0, null, 0, null, null, null, null, null, false,
                    0, null, false, 0, 0, 0, null, false, false, "EN_RECORRIDO");
        }

        Estado conEstado(String nuevo) {
            return new Estado(largadaEn, ultimaLecturaEn, ultimaPos, velocidadMs, avanceM, distanciaRutaM, siguiente,
                    ultimoPuntoId, ultimoPuntoNombre, ultimoPuntoTipo, ultimoPuntoEn, metaEn, enMeta, lecturasFuera,
                    desvioDesde, desvioAbierto, inmovCount, inmovLatSuma, inmovLngSuma, inmovDesde,
                    detencionAbierta, senalPerdida, nuevo);
        }

        Estado conSenalPerdida(boolean perdida) {
            return new Estado(largadaEn, ultimaLecturaEn, ultimaPos, velocidadMs, avanceM, distanciaRutaM, siguiente,
                    ultimoPuntoId, ultimoPuntoNombre, ultimoPuntoTipo, ultimoPuntoEn, metaEn, enMeta, lecturasFuera,
                    desvioDesde, desvioAbierto, inmovCount, inmovLatSuma, inmovLngSuma, inmovDesde,
                    detencionAbierta, perdida, estado);
        }

        Estado conUltima(Instant instante, Coordenada pos) {
            return new Estado(largadaEn, instante, pos, velocidadMs, avanceM, distanciaRutaM, siguiente,
                    ultimoPuntoId, ultimoPuntoNombre, ultimoPuntoTipo, ultimoPuntoEn, metaEn, enMeta, lecturasFuera,
                    desvioDesde, desvioAbierto, inmovCount, inmovLatSuma, inmovLngSuma, inmovDesde,
                    detencionAbierta, senalPerdida, estado);
        }
    }

    /** Cambio de alerta que produjo una lectura. {@code abre} = true crea la alerta; false la cierra. */
    public record Evento(String tipo, boolean abre, Instant instante, Instant desde, Coordenada posicion,
                         Double distanciaRutaM) { }

    public record Resultado(Estado estado, List<Evento> eventos) { }

    private static final double PRECISION_MAXIMA_M = 30;
    private static final double VELOCIDAD_PESO = 0.3;
    private static final double MARGEN_AVANCE_M = 30;
    private static final double VELOCIDAD_MAXIMA_MS = 4;

    private MotorSupervision() { }

    public static Resultado aplicar(Estado previo, Instant instante, Coordenada pos, Double precisionM, Curso c,
                                    ParametrosSupervision p) {
        List<Evento> eventos = new ArrayList<>();
        // Regla 1: las lecturas repetidas o atrasadas no cambian nada.
        if (previo.ultimaLecturaEn() != null && !instante.isAfter(previo.ultimaLecturaEn())) {
            return new Resultado(previo, eventos);
        }
        Estado s = previo;
        // Regla 6: la primera lectura tras perder la señal recupera al nadador y reinicia la inmovilidad.
        if (s.senalPerdida()) {
            s = new Estado(s.largadaEn(), s.ultimaLecturaEn(), s.ultimaPos(), s.velocidadMs(), s.avanceM(),
                    s.distanciaRutaM(), s.siguiente(), s.ultimoPuntoId(), s.ultimoPuntoNombre(), s.ultimoPuntoTipo(),
                    s.ultimoPuntoEn(), s.metaEn(), s.enMeta(), 0, null, s.desvioAbierto(), 0, 0, 0, null,
                    s.detencionAbierta(), false, s.estado());
        }
        // Regla 2: con precisión pobre cuenta como señal, pero no mueve ninguna regla.
        if (precisionM != null && precisionM > PRECISION_MAXIMA_M) {
            return new Resultado(calcularEstado(s.conUltima(instante, pos), p, instante), eventos);
        }

        // Regla 3: avance y distancia a la ruta, dentro de una ventana que impide saltos imposibles.
        Instant referencia = s.ultimaLecturaEn() != null ? s.ultimaLecturaEn() : s.largadaEn();
        double dtSeg = Math.max(0, Duration.between(referencia, instante).toMillis() / 1000.0);
        double desde;
        double hasta;
        if (s.ultimaLecturaEn() == null) {
            desde = 0;
            hasta = c.longitudM(); // primera lectura: el celular puede registrarse ya lejos de la salida
        } else {
            desde = s.avanceM() - MARGEN_AVANCE_M;
            hasta = s.avanceM() + MARGEN_AVANCE_M + VELOCIDAD_MAXIMA_MS * dtSeg;
        }
        Proyeccion.Resultado pr = Proyeccion.proyectar(pos, c, desde, hasta);
        double avance = Math.max(s.avanceM(), pr.avanceM());
        double distancia = pr.distanciaM();

        // Regla 10: velocidad mostrada, media móvil exponencial entre lecturas consecutivas.
        Double velocidad = s.velocidadMs();
        if (s.ultimaPos() != null && dtSeg > 0) {
            double vInst = Geo.distanciaM(s.ultimaPos(), pos) / dtSeg;
            velocidad = s.velocidadMs() == null ? vInst
                    : VELOCIDAD_PESO * vInst + (1 - VELOCIDAD_PESO) * s.velocidadMs();
        }

        // Regla 4: desvío confirmado con lecturas seguidas fuera del umbral; se resuelve dentro del umbral de resolución.
        int fuera = s.lecturasFuera();
        Instant desvioDesde = s.desvioDesde();
        boolean desvioAbierto = s.desvioAbierto();
        if (distancia > p.umbralDesvioM()) {
            fuera++;
            if (desvioDesde == null) desvioDesde = instante;
            if (!desvioAbierto && fuera >= p.confirmacionesDesvio()) {
                desvioAbierto = true;
                eventos.add(new Evento("DESVIO", true, instante, desvioDesde, pos, distancia));
            }
        } else {
            fuera = 0;
            desvioDesde = null;
            if (desvioAbierto && distancia <= p.umbralResolucionDesvioM()) {
                desvioAbierto = false;
                eventos.add(new Evento("DESVIO", false, instante, null, pos, distancia));
            }
        }

        // Regla 5: detención, comparando contra el centro de la inmovilidad en curso (no contra la primera lectura).
        int inmovCount = s.inmovCount();
        double latSuma = s.inmovLatSuma();
        double lngSuma = s.inmovLngSuma();
        Instant inmovDesde = s.inmovDesde();
        boolean detencionAbierta = s.detencionAbierta();
        if (inmovCount == 0) {
            inmovCount = 1;
            latSuma = pos.lat();
            lngSuma = pos.lng();
            inmovDesde = instante;
        } else {
            Coordenada centro = new Coordenada(latSuma / inmovCount, lngSuma / inmovCount);
            if (Geo.distanciaM(pos, centro) > p.movimientoMinimoM()) {
                if (detencionAbierta) {
                    eventos.add(new Evento("DETENCION", false, instante, null, pos, null));
                }
                detencionAbierta = false;
                inmovCount = 1;
                latSuma = pos.lat();
                lngSuma = pos.lng();
                inmovDesde = instante;
            } else {
                inmovCount++;
                latSuma += pos.lat();
                lngSuma += pos.lng();
                long segundos = Duration.between(inmovDesde, instante).getSeconds();
                if (!detencionAbierta && segundos > p.detencionSegundos()) {
                    detencionAbierta = true;
                    eventos.add(new Evento("DETENCION", true, instante, inmovDesde, pos, null));
                }
            }
        }

        // Regla 7: puntos de control en orden estricto; una sola lectura puede superar varios.
        int siguiente = s.siguiente();
        String ultimoId = s.ultimoPuntoId();
        String ultimoNombre = s.ultimoPuntoNombre();
        String ultimoTipo = s.ultimoPuntoTipo();
        Instant ultimoEn = s.ultimoPuntoEn();
        Instant metaEn = s.metaEn();
        boolean enMeta = s.enMeta();
        while (!enMeta && siguiente < c.controles().size()) {
            Curso.Control control = c.controles().get(siguiente);
            if (Geo.distanciaM(pos, control.posicion()) > control.radioM()) break;
            siguiente++;
            ultimoId = control.puntoId();
            ultimoNombre = control.nombre();
            ultimoTipo = control.tipo();
            ultimoEn = instante;
            if ("META".equals(control.tipo())) {
                enMeta = true;
                metaEn = instante;
            }
        }
        // Regla 8: al llegar a meta se cierra lo abierto y ya no se evalúa nada más.
        if (enMeta) {
            if (desvioAbierto) {
                eventos.add(new Evento("DESVIO", false, instante, null, pos, distancia));
            }
            if (detencionAbierta) {
                eventos.add(new Evento("DETENCION", false, instante, null, pos, null));
            }
            desvioAbierto = false;
            detencionAbierta = false;
        }

        Estado nuevo = new Estado(s.largadaEn(), instante, pos, velocidad, avance, distancia, siguiente, ultimoId,
                ultimoNombre, ultimoTipo, ultimoEn, metaEn, enMeta, fuera, desvioDesde, desvioAbierto, inmovCount,
                latSuma, lngSuma, inmovDesde, detencionAbierta, false, s.estado());
        return new Resultado(calcularEstado(nuevo, p, instante), eventos);
    }

    /** Regla 6: pasado el tiempo sin lecturas, el nadador queda sin señal. No abre alertas. */
    public static Estado marcarSinSenal(Estado e, ParametrosSupervision p, Instant ahora) {
        if (e.senalPerdida() || e.enMeta()) return e;
        return calcularEstado(e.conSenalPerdida(true), p, ahora);
    }

    /** Estado mostrado. Precedencia: EN_META > SIN_SENAL > DESVIADO > DETENIDO > REZAGADO > EN_RECORRIDO. */
    static Estado calcularEstado(Estado e, ParametrosSupervision p, Instant ahora) {
        String estado;
        if (e.enMeta()) {
            estado = "EN_META";
        } else if (e.senalPerdida()) {
            estado = "SIN_SENAL";
        } else if (e.desvioAbierto()) {
            estado = "DESVIADO";
        } else if (e.detencionAbierta()) {
            estado = "DETENIDO";
        } else if (rezagado(e, p, ahora)) {
            estado = "REZAGADO";
        } else {
            estado = "EN_RECORRIDO";
        }
        return e.conEstado(estado);
    }

    /** Regla 9: pasado el tiempo mínimo desde la largada, con un ritmo medio por debajo del mínimo. */
    private static boolean rezagado(Estado e, ParametrosSupervision p, Instant ahora) {
        double segundos = Duration.between(e.largadaEn(), ahora).toMillis() / 1000.0;
        return segundos >= p.rezagoTiempoMinimoSeg() && segundos > 0
                && e.avanceM() / segundos < p.rezagoVelocidadMinimaMs();
    }
}
