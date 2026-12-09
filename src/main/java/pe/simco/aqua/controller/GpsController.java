package pe.simco.aqua.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pe.simco.aqua.dto.*;
import pe.simco.aqua.service.GpsService;

@RestController
public class GpsController {
    private final GpsService gps;

    public GpsController(GpsService gps) {
        this.gps = gps;
    }

    @GetMapping("/dispositivos")
    List<DispositivoGpsDto> dispositivos() { return gps.dispositivos(); }

    @GetMapping("/gps/candidatos")
    List<CandidatoGpsDto> candidatos() { return gps.candidatos(); }

    @PostMapping("/asignaciones")
    @ResponseStatus(HttpStatus.CREATED)
    AsignacionDto asignar(@Valid @RequestBody AsignarRequest req) {
        return gps.asignar(req.participanteId(), req.dispositivoId());
    }

    @PatchMapping("/asignaciones/{id}/liberar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void liberar(@PathVariable String id) { gps.liberar(id); }
}
