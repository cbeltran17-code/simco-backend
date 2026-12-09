package pe.simco.aqua.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
import pe.simco.aqua.domain.LecturaRastreo;
import pe.simco.aqua.dto.PosicionDto;
import pe.simco.aqua.exception.ApiException;
import pe.simco.aqua.exception.CodigoError;
import pe.simco.aqua.service.RastreoService;

@RestController
public class RastreoController {
    private final RastreoService rastreo;
    private final ObjectMapper json;

    public RastreoController(RastreoService rastreo, ObjectMapper json) {
        this.rastreo = rastreo;
        this.json = json;
    }

    /** Recibe lo que envía Traccar Client: JSON, formulario o parámetros en la URL. */
    @RequestMapping(value = "/public/rastreo/{clave}", method = {RequestMethod.GET, RequestMethod.POST})
    void recibir(@PathVariable String clave, HttpServletRequest req) throws IOException {
        String tipo = req.getContentType();
        LecturaRastreo lectura;
        if (tipo != null && tipo.startsWith("application/json")) {
            try {
                lectura = LecturaRastreo.deJson(json.readTree(req.getInputStream()));
            } catch (com.fasterxml.jackson.core.JacksonException e) {
                throw new ApiException(CodigoError.VALIDACION, "JSON no válido.");
            }
        } else {
            Map<String, String> parametros = new HashMap<>();
            req.getParameterMap().forEach((k, v) -> parametros.put(k, v[0]));
            lectura = LecturaRastreo.deParametros(parametros);
        }
        rastreo.registrar(clave, lectura);
    }

    @GetMapping("/gps/posiciones")
    List<PosicionDto> posiciones() { return rastreo.ultimas(); }
}
