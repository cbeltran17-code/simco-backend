package pe.simco.aqua.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import pe.simco.aqua.dto.Sprint2Dto.Alerta;
import pe.simco.aqua.dto.Sprint2Dto.LecturasRequest;
import pe.simco.aqua.dto.Sprint2Dto.ResolverAlertaRequest;
import pe.simco.aqua.dto.Sprint2Dto.ResultadoLecturas;
import pe.simco.aqua.dto.Sprint2Dto.SeguimientoNadador;
import pe.simco.aqua.service.CanalTiempoReal;
import pe.simco.aqua.service.SupervisionService;

/** Posiciones en vivo, alertas y lecturas de los dispositivos (docs/integracion-backend-sprint2.md §2). */
@RestController
public class SupervisionController {
    private final SupervisionService supervision;
    private final CanalTiempoReal canal;

    public SupervisionController(SupervisionService supervision, CanalTiempoReal canal) {
        this.supervision = supervision;
        this.canal = canal;
    }

    @PostMapping("/dispositivos/lecturas")
    ResponseEntity<ResultadoLecturas> lecturas(@RequestHeader(name = "X-Clave-Rastreo", required = false) String clave,
                                               @RequestBody LecturasRequest req) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(supervision.ingerir(clave, req.lecturas()));
    }

    @GetMapping("/posiciones/nadadores")
    List<SeguimientoNadador> nadadores() { return supervision.nadadores(); }

    @GetMapping(value = "/posiciones/stream", produces = "text/event-stream")
    SseEmitter posiciones() { return canal.suscribirPosiciones(); }

    @GetMapping("/alertas")
    List<Alerta> alertas(@RequestParam(required = false) String estado,
                         @RequestParam(required = false) String tipo,
                         @RequestParam(required = false) String inscripcionId,
                         @RequestParam(required = false, defaultValue = "false") boolean soloAbiertas) {
        return supervision.alertas(estado, tipo, inscripcionId, soloAbiertas);
    }

    @GetMapping(value = "/alertas/stream", produces = "text/event-stream")
    SseEmitter alertasStream() { return canal.suscribirAlertas(); }

    @PostMapping("/alertas/{id}/reconocer")
    Alerta reconocer(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        return supervision.reconocer(id, jwt.getSubject());
    }

    @PostMapping("/alertas/{id}/resolver")
    Alerta resolver(@PathVariable String id, @RequestBody ResolverAlertaRequest req,
                    @AuthenticationPrincipal Jwt jwt) {
        return supervision.resolver(id, req.nota(), jwt.getSubject());
    }
}
