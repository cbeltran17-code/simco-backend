package pe.simco.aqua.integracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class SupervisionTest extends IntegracionBase {
    private static final String CLAVE = "clave-pruebas";
    private static final Map<String, Object> LINEA = Map.of(
            "nombre", "Línea de prueba",
            "cerrada", false,
            "trazado", List.of(Map.of("lat", -11.850, "lng", -75.500), Map.of("lat", -11.850, "lng", -75.490)),
            "puntosControl", List.of(
                    Map.of("nombre", "Salida", "tipo", "SALIDA", "orden", 1, "radioM", 20,
                            "posicion", Map.of("lat", -11.850, "lng", -75.500)),
                    Map.of("nombre", "Meta", "tipo", "META", "orden", 2, "radioM", 20,
                            "posicion", Map.of("lat", -11.850, "lng", -75.490))));

    private JsonNode enviar(String metodo, String ruta, String token, Object cuerpo) throws Exception {
        var req = (metodo.equals("POST") ? post(ruta) : put(ruta)).header("Authorization", token);
        if (cuerpo != null) {
            req = req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo));
        }
        return cuerpo(mvc.perform(req).andReturn());
    }

    private int estadoDe(String metodo, String ruta, String token, Object cuerpo) throws Exception {
        var req = (metodo.equals("POST") ? post(ruta) : put(ruta)).header("Authorization", token);
        if (cuerpo != null) {
            req = req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo));
        }
        return mvc.perform(req).andReturn().getResponse().getStatus();
    }

    private int lecturas(String clave, List<Map<String, Object>> lista) throws Exception {
        return mvc.perform(post("/dispositivos/lecturas").header("X-Clave-Rastreo", clave)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("lecturas", lista)))).andReturn().getResponse().getStatus();
    }

    private static Map<String, Object> lectura(String dispositivo, Instant instante, double lat, double lng) {
        return Map.of("dispositivoId", dispositivo, "instante", instante.toString(),
                "posicion", Map.of("lat", lat, "lng", lng));
    }

    @Test
    void sigueAUnNadadorDetectaUnDesvioYLoAtiendeHastaResolver() throws Exception {
        String admin = admin();
        String rutaId = cuerpo(mvc.perform(post("/rutas").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(LINEA))).andReturn())
                .get("id").asText();

        JsonNode grupo = obtener("/competicion/grupos", admin).get(0);
        String distancia = grupo.get("distanciaId").asText();
        String modalidad = grupo.get("modalidadId").asText();
        assertThat(estadoDe("PUT", "/distancias/" + distancia + "/ruta", admin,
                Map.of("rutaId", rutaId, "vueltas", 1))).isEqualTo(200);
        assertThat(estadoDe("POST", "/competicion/largadas", admin,
                Map.of("distanciaId", distancia, "modalidadId", modalidad))).isEqualTo(201);

        JsonNode nadadores = obtener("/posiciones/nadadores", admin);
        assertThat(nadadores.size()).isGreaterThan(0);
        JsonNode nadador = nadadores.get(0);
        String dispositivo = nadador.get("dispositivoId").asText();
        assertThat(nadador.get("puntosTotales").asInt()).isEqualTo(2);

        Instant base = Instant.now().plusSeconds(5);
        // Clave incorrecta: no se acepta nada.
        assertThat(lecturas("otra-clave", List.of(lectura(dispositivo, base, -11.850, -75.500)))).isEqualTo(401);
        // Dispositivo sin asignación: se rechaza solo esa lectura.
        var mixto = cuerpo(mvc.perform(post("/dispositivos/lecturas").header("X-Clave-Rastreo", CLAVE)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("lecturas", List.of(
                        lectura("GPS-SIN-ASIGNAR", base, -11.850, -75.500),
                        lectura(dispositivo, base.plusSeconds(10), -11.850, -75.500)))))).andReturn());
        assertThat(mixto.get("aceptadas").asInt()).isEqualTo(1);
        assertThat(mixto.get("rechazadas").get(0).get("codigo").asText()).isEqualTo("DISPOSITIVO_SIN_ASIGNACION");

        // Avanza por la línea y luego se aleja 111 m (3 lecturas seguidas = desvío confirmado).
        assertThat(lecturas(CLAVE, List.of(
                lectura(dispositivo, base.plusSeconds(40), -11.850, -75.495),
                lectura(dispositivo, base.plusSeconds(100), -11.849, -75.495),
                lectura(dispositivo, base.plusSeconds(130), -11.849, -75.495),
                lectura(dispositivo, base.plusSeconds(160), -11.849, -75.495)))).isEqualTo(202);

        JsonNode tras = obtener("/posiciones/nadadores", admin).get(0);
        assertThat(tras.get("estado").asText()).isEqualTo("DESVIADO");
        assertThat(tras.get("progresoM").asDouble()).isGreaterThan(400);

        JsonNode abiertas = obtener("/alertas?soloAbiertas=true", admin);
        assertThat(abiertas.size()).isEqualTo(1);
        String alertaId = abiertas.get(0).get("id").asText();
        assertThat(abiertas.get(0).get("tipo").asText()).isEqualTo("DESVIO");
        assertThat(abiertas.get(0).get("estado").asText()).isEqualTo("ACTIVA");

        // Un nadador no puede resolver sin reconocer antes; la nota se valida primero.
        assertThat(estadoDe("POST", "/alertas/" + alertaId + "/resolver", admin, Map.of("nota", "bien"))).isEqualTo(400);
        assertThat(estadoDe("POST", "/alertas/" + alertaId + "/resolver", admin,
                Map.of("nota", "Se resolvió en el puesto de control"))).isEqualTo(409);

        JsonNode reconocida = enviar("POST", "/alertas/" + alertaId + "/reconocer", admin, null);
        assertThat(reconocida.get("estado").asText()).isEqualTo("RECONOCIDA");
        assertThat(reconocida.get("reconocidaPorNombre").asText()).isNotBlank();

        JsonNode resuelta = enviar("POST", "/alertas/" + alertaId + "/resolver", admin,
                Map.of("nota", "  Se resolvió   en el puesto de control "));
        assertThat(resuelta.get("estado").asText()).isEqualTo("RESUELTA");
        assertThat(resuelta.get("nota").asText()).isEqualTo("Se resolvió en el puesto de control");
    }

    @Test
    void elEnvioDeTraccarAlimentaElAvanceDelNadador() throws Exception {
        String admin = admin();
        String rutaId = cuerpo(mvc.perform(post("/rutas").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(LINEA))).andReturn())
                .get("id").asText();
        JsonNode grupo = obtener("/competicion/grupos", admin).get(0);
        String distancia = grupo.get("distanciaId").asText();
        String modalidad = grupo.get("modalidadId").asText();
        assertThat(estadoDe("PUT", "/distancias/" + distancia + "/ruta", admin,
                Map.of("rutaId", rutaId, "vueltas", 1))).isEqualTo(200);
        assertThat(estadoDe("POST", "/competicion/largadas", admin,
                Map.of("distanciaId", distancia, "modalidadId", modalidad))).isEqualTo(201);

        JsonNode nadador = obtener("/posiciones/nadadores", admin).get(0);
        String codigo = nadador.get("dispositivoCodigo").asText();
        Instant ahora = Instant.now().plusSeconds(40);
        String cuerpo = """
                {"device_id":"%s","location":{"timestamp":"%s",
                 "coords":{"latitude":-11.850,"longitude":-75.495}}}
                """.formatted(codigo, ahora.toString());
        mvc.perform(post("/public/rastreo/clave-pruebas").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk());

        JsonNode tras = obtener("/posiciones/nadadores", admin).get(0);
        assertThat(tras.get("progresoM").asDouble()).isGreaterThan(400);
    }

    @Test
    void reiniciarDejaLaCompeticionComoAntesDeLargar() throws Exception {
        String admin = admin();
        String rutaId = cuerpo(mvc.perform(post("/rutas").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(LINEA))).andReturn())
                .get("id").asText();
        JsonNode grupo = obtener("/competicion/grupos", admin).get(0);
        String distancia = grupo.get("distanciaId").asText();
        String modalidad = grupo.get("modalidadId").asText();
        estadoDe("PUT", "/distancias/" + distancia + "/ruta", admin, Map.of("rutaId", rutaId, "vueltas", 1));
        assertThat(estadoDe("POST", "/competicion/largadas", admin,
                Map.of("distanciaId", distancia, "modalidadId", modalidad))).isEqualTo(201);
        assertThat(estadoDe("POST", "/competicion/finalizar", admin, Map.of())).isEqualTo(200);

        JsonNode reiniciada = enviar("POST", "/competicion/reiniciar", admin, null);
        assertThat(reiniciada.get("estado").asText()).isEqualTo("PROGRAMADO");
        assertThat(reiniciada.get("largadas").size()).isZero();
        assertThat(obtener("/posiciones/nadadores", admin).size()).isZero();

        assertThat(estadoDe("POST", "/competicion/largadas", admin,
                Map.of("distanciaId", distancia, "modalidadId", modalidad))).isEqualTo(201);
    }

    @Test
    void preparadoMuestraLosNadadoresEnLaSalidaAntesDeLargar() throws Exception {
        String admin = admin();
        String rutaId = cuerpo(mvc.perform(post("/rutas").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(LINEA))).andReturn())
                .get("id").asText();
        JsonNode grupo = obtener("/competicion/grupos", admin).get(0);
        String distancia = grupo.get("distanciaId").asText();
        String modalidad = grupo.get("modalidadId").asText();
        estadoDe("PUT", "/distancias/" + distancia + "/ruta", admin, Map.of("rutaId", rutaId, "vueltas", 1));
        Map<String, Object> grupoCuerpo = Map.of("distanciaId", distancia, "modalidadId", modalidad);

        assertThat(estadoDe("POST", "/competicion/preparaciones", admin, grupoCuerpo)).isEqualTo(201);
        JsonNode antes = obtener("/posiciones/nadadores", admin);
        assertThat(antes.get(0).get("estado").asText()).isEqualTo("PREPARADO");
        assertThat(obtener("/competicion/grupos", admin).get(0).get("preparado").asBoolean()).isTrue();

        // Llega a la salida con senal reciente: queda listo.
        String codigo = antes.get(0).get("dispositivoCodigo").asText();
        String cuerpo = """
                {"device_id":"%s","location":{"timestamp":"%s",
                 "coords":{"latitude":-11.850,"longitude":-75.500}}}
                """.formatted(codigo, Instant.now().toString());
        mvc.perform(post("/public/rastreo/clave-pruebas").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isOk());
        assertThat(obtener("/posiciones/nadadores", admin).get(0).get("estado").asText()).isEqualTo("EN_SALIDA");

        // Deshacer la preparacion quita a sus nadadores de la vista.
        assertThat(mvc.perform(delete("/competicion/preparaciones/" + distancia + "/" + modalidad)
                .header("Authorization", admin)).andReturn().getResponse().getStatus()).isEqualTo(204);
        assertThat(obtener("/posiciones/nadadores", admin).size()).isZero();

        // Preparar de nuevo y largar: el grupo deja de estar preparado y empieza el seguimiento.
        estadoDe("POST", "/competicion/preparaciones", admin, grupoCuerpo);
        assertThat(estadoDe("POST", "/competicion/largadas", admin, grupoCuerpo)).isEqualTo(201);
        assertThat(obtener("/competicion/grupos", admin).get(0).get("preparado").asBoolean()).isFalse();
        assertThat(obtener("/posiciones/nadadores", admin).get(0).get("estado").asText()).isEqualTo("EN_RECORRIDO");
    }
}
