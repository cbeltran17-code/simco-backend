package pe.simco.aqua.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import pe.simco.aqua.domain.EstadoInscripcion;
import pe.simco.aqua.domain.ListaLargada;
import pe.simco.aqua.dto.*;
import pe.simco.aqua.service.CorreoService;
import pe.simco.aqua.service.InscripcionService;
import pe.simco.aqua.service.ListaLargadaService;

@RestController
public class InscripcionController {
    private final InscripcionService inscripciones;
    private final CorreoService correos;
    private final ListaLargadaService largada;

    public InscripcionController(InscripcionService inscripciones, CorreoService correos,
            ListaLargadaService largada) {
        this.inscripciones = inscripciones;
        this.correos = correos;
        this.largada = largada;
    }

    @GetMapping("/inscripciones")
    List<InscripcionDetalleDto> listar(@RequestParam(required = false) EstadoInscripcion estado,
            @RequestParam(required = false) String distanciaId, @RequestParam(required = false) String modalidadId,
            @RequestParam(required = false) String categoriaId, @RequestParam(required = false) String q) {
        return inscripciones.listar(estado, distanciaId, modalidadId, categoriaId, q);
    }

    @GetMapping("/inscripciones/{id}")
    InscripcionDetalleDto obtener(@PathVariable String id) {
        return inscripciones.obtener(id);
    }

    @PostMapping(value = "/inscripciones", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    InscripcionDetalleDto crear(@RequestPart("datos") RegistrarInscripcionDto datos,
            @RequestPart(value = "recibo", required = false) MultipartFile recibo) {
        return inscripciones.registrar(datos, recibo, false);
    }

    @PatchMapping(value = "/inscripciones/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    InscripcionDetalleDto actualizar(@PathVariable String id,
            @RequestPart(value = "datos", required = false) ActualizarInscripcionDto datos,
            @RequestPart(value = "recibo", required = false) MultipartFile recibo) {
        return inscripciones.actualizar(id, datos, recibo);
    }

    @PutMapping(value = "/inscripciones/{id}/recibo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    InscripcionDetalleDto adjuntarRecibo(@PathVariable String id, @RequestPart("recibo") MultipartFile recibo) {
        return inscripciones.adjuntarRecibo(id, recibo);
    }

    /** El correo se envía después de confirmar la aprobación. */
    @PostMapping("/inscripciones/{id}/aprobar")
    ResultadoAprobacionDto aprobar(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        String correoId = inscripciones.aprobar(id, jwt.getSubject());
        CorreoEnviadoDto correo = correos.enviar(correoId);
        return new ResultadoAprobacionDto(inscripciones.obtener(id), correo);
    }

    @PostMapping("/inscripciones/{id}/rechazar")
    InscripcionDetalleDto rechazar(@PathVariable String id, @RequestBody RechazoRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        return inscripciones.rechazar(id, req.motivo(), jwt.getSubject());
    }

    @GetMapping("/lista-largada")
    List<ListaLargada.Grupo> listaLargada() {
        return largada.generar();
    }

    @GetMapping("/correos")
    List<CorreoEnviadoDto> correos(@RequestParam(required = false) String inscripcionId) {
        return correos.listar(inscripcionId);
    }
}
