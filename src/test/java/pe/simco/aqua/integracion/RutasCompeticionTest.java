package pe.simco.aqua.integracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class RutasCompeticionTest extends IntegracionBase {

    private static final Map<String, Object> TRIANGULO = Map.of(
            "nombre", "Triángulo laguna",
            "cerrada", true,
            "trazado", List.of(
                    Map.of("lat", -11.800, "lng", -75.500),
                    Map.of("lat", -11.800, "lng", -75.490),
                    Map.of("lat", -11.790, "lng", -75.495)),
            "puntosControl", List.of(
                    punto("Salida", "SALIDA", 1, -11.800, -75.500),
                    punto("Boya norte", "BOYA", 2, -11.800, -75.490),
                    punto("Meta", "META", 3, -11.790, -75.495)));

    private static Map<String, Object> punto(String nombre, String tipo, int orden, double lat, double lng) {
        return Map.of("nombre", nombre, "tipo", tipo, "orden", orden, "radioM", 20,
                "posicion", Map.of("lat", lat, "lng", lng));
    }

    private MockMvcBody enviar(String ruta, String token, Object cuerpo) throws Exception {
        return new MockMvcBody(mvc.perform(post(ruta).header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo))).andReturn());
    }

    private record MockMvcBody(org.springframework.test.web.servlet.MvcResult res) {
        int estado() { return res.getResponse().getStatus(); }
    }

    @Test
    void creaUnaRutaCalculaSuLongitudYRechazaNombresRepetidosYMetaFaltante() throws Exception {
        String admin = admin();
        var creada =  enviar("/rutas", admin, TRIANGULO);
        assertThat(creada.estado()).isEqualTo(201);
        assertThat(cuerpo(creada.res()).get("longitudM").asDouble()).isGreaterThan(1000);

        assertThat(enviar("/rutas", admin, TRIANGULO).estado()).isEqualTo(409);

        Map<String, Object> sinMeta = new java.util.HashMap<>(TRIANGULO);
        sinMeta.put("nombre", "Sin meta");
        sinMeta.put("puntosControl", List.of(punto("Salida", "SALIDA", 1, -11.800, -75.500)));
        var rechazada =  enviar("/rutas", admin, sinMeta);
        assertThat(rechazada.estado()).isEqualTo(422);
        assertThat(cuerpo(rechazada.res()).get("codigo").asText()).isEqualTo("RUTA_SIN_META");
    }

    @Test
    void asignaVueltasYDejaLargarSoloLasDistanciasConRuta() throws Exception {
        String admin = admin();
        String rutaId = cuerpo(enviar("/rutas", admin, TRIANGULO).res()).get("id").asText();

        var grupos = cuerpo(mvc.perform(get("/competicion/grupos").header("Authorization", admin)).andReturn());
        assertThat(grupos.size()).isGreaterThan(0);
        String distancia = grupos.get(0).get("distanciaId").asText();
        String modalidad = grupos.get(0).get("modalidadId").asText();
        assertThat(grupos.get(0).get("rutaConfigurada").asBoolean()).isFalse();

        var vueltasMal = mvc.perform(put("/distancias/" + distancia + "/ruta").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("rutaId", rutaId, "vueltas", 0)))).andReturn();
        assertThat(vueltasMal.getResponse().getStatus()).isEqualTo(422);
        assertThat(cuerpo(vueltasMal).get("campo").asText()).isEqualTo("vueltas");

        var asignada = mvc.perform(put("/distancias/" + distancia + "/ruta").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("rutaId", rutaId, "vueltas", 2)))).andReturn();
        assertThat(asignada.getResponse().getStatus()).isEqualTo(200);

        var largada =  enviar("/competicion/largadas", admin,
                Map.of("distanciaId", distancia, "modalidadId", modalidad));
        assertThat(largada.estado()).isEqualTo(201);
        assertThat(enviar("/competicion/largadas", admin,
                Map.of("distanciaId", distancia, "modalidadId", modalidad)).estado()).isEqualTo(409);

        var estado = cuerpo(mvc.perform(get("/competicion").header("Authorization", admin)).andReturn());
        assertThat(estado.get("estado").asText()).isEqualTo("EN_CURSO");

        var bloqueada = mvc.perform(put("/rutas/" + rutaId).header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(TRIANGULO))).andReturn();
        assertThat(bloqueada.getResponse().getStatus()).isEqualTo(409);
        assertThat(cuerpo(bloqueada).get("codigo").asText()).isEqualTo("RUTA_BLOQUEADA");
    }

    @Test
    void finalizarUnaSolaVezYRolesCorrectos() throws Exception {
        String admin = admin();
        String juez = token("juez@simco.pe", "Juez123!");
        assertThat(mvc.perform(get("/rutas").header("Authorization", juez)).andReturn()
                .getResponse().getStatus()).isEqualTo(403);
        assertThat(mvc.perform(get("/competicion").header("Authorization", juez)).andReturn()
                .getResponse().getStatus()).isEqualTo(200);

        var fin =  enviar("/competicion/finalizar", admin, Map.of());
        assertThat(fin.estado()).isEqualTo(200);
        assertThat(cuerpo(fin.res()).get("estado").asText()).isEqualTo("FINALIZADO");
        assertThat(enviar("/competicion/finalizar", admin, Map.of()).estado()).isEqualTo(409);
    }
}
