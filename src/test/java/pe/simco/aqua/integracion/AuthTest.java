package pe.simco.aqua.integracion;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** HU-03. */
class AuthTest extends IntegracionBase {
    @Test
    void loginCorrectoEIncorrecto() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"juez@simco.pe\",\"password\":\"Juez123!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.rol").value("JUEZ"))
                .andExpect(jsonPath("$.usuario.password").doesNotExist())
                .andExpect(jsonPath("$.usuario.passwordHash").doesNotExist());
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"juez@simco.pe\",\"password\":\"mala\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("CREDENCIALES_INVALIDAS"));
    }

    @Test
    void autorizacionPorRol() throws Exception {
        mvc.perform(get("/inscripciones")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"));
        String juez = token("juez@simco.pe", "Juez123!");
        mvc.perform(get("/inscripciones").header("Authorization", juez)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
        mvc.perform(get("/dashboard/resumen").header("Authorization", juez)).andExpect(status().isOk());
        String org = token("org@simco.pe", "Org123!");
        mvc.perform(get("/dispositivos").header("Authorization", org)).andExpect(status().isOk());
        mvc.perform(get("/correos").header("Authorization", org)).andExpect(status().isForbidden());
        mvc.perform(get("/catalogos/evento").header("Authorization", "Bearer vencido")).andExpect(status().isOk());
    }
}
