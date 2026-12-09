package pe.simco.aqua.integracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class RastreoTest extends IntegracionBase {
    private static final String CUERPO = """
            {"device_id":"GPS-003","location":{"timestamp":"2026-01-02T03:04:05Z",
             "coords":{"latitude":-11.74,"longitude":-75.5}}}
            """;

    @Test
    void guardaLaUbicacionSinDuplicarYLaMuestra() throws Exception {
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/public/rastreo/clave-pruebas").contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                    .andExpect(status().isOk());
        }
        var lista = obtener("/gps/posiciones", admin());
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).get("dispositivo").asText()).isEqualTo("GPS-003");
        assertThat(lista.get(0).get("latitud").asDouble()).isEqualTo(-11.74);
    }

    @Test
    void rechazaClaveIncorrectaYDispositivoDesconocido() throws Exception {
        mvc.perform(post("/public/rastreo/otra").contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/public/rastreo/clave-pruebas").param("id", "NO-EXISTE").param("lat", "1").param("lon", "1"))
                .andExpect(status().isNotFound());
    }
}
