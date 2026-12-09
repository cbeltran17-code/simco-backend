package pe.simco.aqua.controller;

import java.nio.charset.StandardCharsets;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pe.simco.aqua.service.ReciboService;

/** Sirve el recibo solo con una firma vigente. */
@RestController
public class ArchivoController {
    private final ReciboService recibos;

    public ArchivoController(ReciboService recibos) {
        this.recibos = recibos;
    }

    @GetMapping("/archivos/recibos/{inscripcionId}")
    ResponseEntity<byte[]> recibo(@PathVariable String inscripcionId, @RequestParam long expira,
            @RequestParam String firma) {
        var d = recibos.descargar(inscripcionId, expira, firma);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(d.tipo()))
                .header("Content-Disposition",
                        ContentDisposition.inline().filename(d.nombre(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'; sandbox")
                .cacheControl(CacheControl.noStore())
                .body(d.contenido());
    }
}
