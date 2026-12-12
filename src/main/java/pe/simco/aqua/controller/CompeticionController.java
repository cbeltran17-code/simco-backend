package pe.simco.aqua.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import pe.simco.aqua.dto.Sprint2Dto.Competicion;
import pe.simco.aqua.dto.Sprint2Dto.GrupoCarrera;
import pe.simco.aqua.dto.Sprint2Dto.Largada;
import pe.simco.aqua.dto.Sprint2Dto.LargadaRequest;
import pe.simco.aqua.service.CompeticionService;

@RestController
public class CompeticionController {
    private final CompeticionService competicion;

    public CompeticionController(CompeticionService competicion) {
        this.competicion = competicion;
    }

    @GetMapping("/competicion")
    Competicion estado() { return competicion.estado(); }

    @GetMapping("/competicion/grupos")
    List<GrupoCarrera> grupos() { return competicion.grupos(); }

    @PostMapping("/competicion/largadas")
    @ResponseStatus(HttpStatus.CREATED)
    Largada largar(@RequestBody LargadaRequest req, @AuthenticationPrincipal Jwt jwt) {
        return competicion.largar(req.distanciaId(), req.modalidadId(), jwt.getSubject());
    }

    @PostMapping("/competicion/finalizar")
    Competicion finalizar() { return competicion.finalizar(); }

    @PostMapping("/competicion/preparaciones")
    @ResponseStatus(HttpStatus.CREATED)
    void preparar(@RequestBody LargadaRequest req, @AuthenticationPrincipal Jwt jwt) {
        competicion.preparar(req.distanciaId(), req.modalidadId(), jwt.getSubject());
    }

    @DeleteMapping("/competicion/preparaciones/{distanciaId}/{modalidadId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deshacerPreparacion(@PathVariable String distanciaId, @PathVariable String modalidadId) {
        competicion.deshacerPreparacion(distanciaId, modalidadId);
    }

    @PostMapping("/competicion/reiniciar")
    Competicion reiniciar() { return competicion.reiniciar(); }
}
