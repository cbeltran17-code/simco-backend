package pe.simco.aqua.service;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import pe.simco.aqua.dto.Sprint2Dto.ActualizacionPosiciones;
import pe.simco.aqua.dto.Sprint2Dto.EventoAlerta;

/**
 * Canal en tiempo real por Server-Sent Events (docs/integracion-backend-sprint2.md §2, variante SSE).
 * Cada suscriptor recibe los cambios de posiciones y de alertas. Un comentario de latido cada 15 s evita
 * que los intermediarios cierren la conexión.
 */
@Component
public class CanalTiempoReal {
    private static final long DURACION_MS = 30 * 60_000L;

    private final Set<SseEmitter> posiciones = ConcurrentHashMap.newKeySet();
    private final Set<SseEmitter> alertas = ConcurrentHashMap.newKeySet();

    public SseEmitter suscribirPosiciones() {
        return suscribir(posiciones);
    }

    public SseEmitter suscribirAlertas() {
        return suscribir(alertas);
    }

    public void publicarPosiciones(ActualizacionPosiciones cambios) {
        enviar(posiciones, "posiciones", cambios);
    }

    public void publicarAlerta(EventoAlerta evento) {
        enviar(alertas, "alerta", evento);
    }

    @Scheduled(fixedDelay = 15_000, initialDelay = 15_000)
    void latido() {
        latido(posiciones);
        latido(alertas);
    }

    private SseEmitter suscribir(Set<SseEmitter> destinos) {
        var emisor = new SseEmitter(DURACION_MS);
        destinos.add(emisor);
        emisor.onCompletion(() -> destinos.remove(emisor));
        emisor.onTimeout(() -> destinos.remove(emisor));
        emisor.onError(e -> destinos.remove(emisor));
        try {
            emisor.send(SseEmitter.event().comment("conectado"));
        } catch (IOException e) {
            destinos.remove(emisor);
        }
        return emisor;
    }

    private void enviar(Set<SseEmitter> destinos, String nombre, Object dato) {
        for (SseEmitter emisor : destinos) {
            try {
                emisor.send(SseEmitter.event().name(nombre).data(dato));
            } catch (IOException | IllegalStateException e) {
                destinos.remove(emisor);
            }
        }
    }

    private void latido(Set<SseEmitter> destinos) {
        for (SseEmitter emisor : destinos) {
            try {
                emisor.send(SseEmitter.event().comment("latido"));
            } catch (IOException | IllegalStateException e) {
                destinos.remove(emisor);
            }
        }
    }
}
