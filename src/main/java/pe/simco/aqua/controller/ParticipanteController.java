package pe.simco.aqua.controller;

import java.util.List;
import org.springframework.web.bind.annotation.*;
import pe.simco.aqua.dto.*;
import pe.simco.aqua.service.ParticipanteService;

@RestController
@RequestMapping("/participantes")
public class ParticipanteController {
    private final ParticipanteService participantes;

    public ParticipanteController(ParticipanteService participantes) {
        this.participantes = participantes;
    }

    @GetMapping
    List<ParticipanteDetalleDto> listar() { return participantes.listar(); }

    @GetMapping("/{id}")
    ParticipanteDetalleDto obtener(@PathVariable String id) { return participantes.obtener(id); }

    @PutMapping("/{id}")
    ParticipanteDto actualizar(@PathVariable String id, @RequestBody DatosParticipanteDto datos) {
        return participantes.actualizar(id, datos);
    }
}
