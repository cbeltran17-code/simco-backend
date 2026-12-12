package pe.simco.aqua.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import pe.simco.aqua.dto.Sprint2Dto.AsignacionRuta;
import pe.simco.aqua.dto.Sprint2Dto.AsignarRutaRequest;
import pe.simco.aqua.dto.Sprint2Dto.ParametrosSupervision;
import pe.simco.aqua.dto.Sprint2Dto.Ruta;
import pe.simco.aqua.dto.Sprint2Dto.RutaBorrador;
import pe.simco.aqua.service.RutaService;

@RestController
public class RutaController {
    private final RutaService rutas;

    public RutaController(RutaService rutas) {
        this.rutas = rutas;
    }

    @GetMapping("/rutas")
    List<Ruta> listar() { return rutas.listar(); }

    @PostMapping("/rutas")
    @ResponseStatus(HttpStatus.CREATED)
    Ruta crear(@RequestBody RutaBorrador b, @AuthenticationPrincipal Jwt jwt) {
        return rutas.crear(b, jwt.getSubject());
    }

    @PutMapping("/rutas/{id}")
    Ruta actualizar(@PathVariable String id, @RequestBody RutaBorrador b, @AuthenticationPrincipal Jwt jwt) {
        return rutas.actualizar(id, b, jwt.getSubject());
    }

    @DeleteMapping("/rutas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void eliminar(@PathVariable String id) { rutas.eliminar(id); }

    @GetMapping("/rutas/asignaciones")
    List<AsignacionRuta> asignaciones() { return rutas.asignaciones(); }

    @PutMapping("/distancias/{distanciaId}/ruta")
    AsignacionRuta asignar(@PathVariable String distanciaId, @RequestBody AsignarRutaRequest req) {
        return rutas.asignar(distanciaId, req);
    }

    @DeleteMapping("/distancias/{distanciaId}/ruta")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void quitarAsignacion(@PathVariable String distanciaId) { rutas.quitarAsignacion(distanciaId); }

    @GetMapping("/supervision/parametros")
    ParametrosSupervision parametros() { return rutas.parametros(); }

    @PutMapping("/supervision/parametros")
    ParametrosSupervision actualizarParametros(@RequestBody ParametrosSupervision p) {
        return rutas.actualizarParametros(p);
    }
}
