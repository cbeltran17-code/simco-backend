package pe.simco.aqua.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import pe.simco.aqua.dto.*;
import pe.simco.aqua.service.CatalogoService;
import pe.simco.aqua.service.InscripcionService;

@RestController
@RequestMapping("/public")
public class PublicoController {
    private final InscripcionService inscripciones;
    private final CatalogoService catalogos;

    public PublicoController(InscripcionService inscripciones, CatalogoService catalogos) {
        this.inscripciones = inscripciones;
        this.catalogos = catalogos;
    }

    @GetMapping("/inscripciones/dni-disponible")
    DniDisponibleDto dniDisponible(@RequestParam(required = false) String dni,
            @RequestParam(required = false) String excluirParticipanteId) {
        return new DniDisponibleDto(inscripciones.dniDisponible(dni, excluirParticipanteId));
    }

    @GetMapping("/cupos")
    List<CupoEstadoDto> cupos() { return catalogos.estadoCupos(); }

    @PostMapping(value = "/inscripciones", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    InscripcionDetalleDto registrar(@RequestPart("datos") RegistrarInscripcionDto datos,
            @RequestPart(value = "recibo", required = false) MultipartFile recibo) {
        return inscripciones.registrar(datos, recibo, true);
    }
}
