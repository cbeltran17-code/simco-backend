package pe.simco.aqua.controller;

import java.util.List;
import org.springframework.web.bind.annotation.*;
import pe.simco.aqua.dto.*;
import pe.simco.aqua.service.CatalogoService;

@RestController
@RequestMapping("/catalogos")
public class CatalogoController {
    private final CatalogoService catalogos;

    public CatalogoController(CatalogoService catalogos) {
        this.catalogos = catalogos;
    }

    @GetMapping("/evento")
    EventoDto evento() { return catalogos.evento(); }

    @GetMapping("/distancias")
    List<DistanciaDto> distancias() { return catalogos.distancias(); }

    @GetMapping("/modalidades")
    List<ModalidadDto> modalidades() { return catalogos.modalidades(); }

    @GetMapping("/categorias")
    List<CategoriaDto> categorias() { return catalogos.categorias(); }

    @GetMapping("/configuracion-cupos")
    List<ConfiguracionCupoDto> configuracionCupos() { return catalogos.configuracionCupos(); }

    @GetMapping("/clubes")
    List<ClubDto> clubes() { return catalogos.clubes(); }
}
