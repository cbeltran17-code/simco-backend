package pe.simco.aqua.integracion;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import pe.simco.aqua.service.SemillaCorreos;

/** PostgreSQL real; cada prueba parte de la semilla. Las rutas van sin el context path /api. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class IntegracionBase {
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    static {
        POSTGRES.start();
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired Flyway flyway;
    @Autowired SemillaCorreos semillaCorreos;
    @MockitoBean JavaMailSender mail;

    @BeforeEach
    void reiniciar() throws Exception {
        flyway.clean();
        flyway.migrate();
        semillaCorreos.run(null);
    }

    static final byte[] PDF = "%PDF-1.4 prueba".getBytes(StandardCharsets.US_ASCII);

    String token(String email, String password) throws Exception {
        var res = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password)))).andReturn();
        return "Bearer " + cuerpo(res).get("token").asText();
    }

    String admin() throws Exception {
        return token("admin@simco.pe", "Admin123!");
    }

    JsonNode cuerpo(MvcResult res) throws Exception {
        return json.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    JsonNode obtener(String ruta, String token) throws Exception {
        return cuerpo(mvc.perform(get(ruta).header("Authorization", token)).andReturn());
    }

    static Map<String, Object> registro(String dni, String fechaNacimiento, String distanciaId) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("dni", dni);
        p.put("nombres", "Nuevo");
        p.put("apellidos", "Nadador Prueba");
        p.put("fechaNacimiento", fechaNacimiento);
        p.put("genero", "MASCULINO");
        p.put("email", "n" + dni + "@correo.com");
        p.put("tallaCamiseta", "M");
        return Map.of("participante", p, "distanciaId", distanciaId, "modalidadId", "comp", "aceptaTerminos", true);
    }

    MockHttpServletRequestBuilder registrarPublico(Map<String, Object> datos) throws Exception {
        return multipart("/public/inscripciones")
                .file(new MockMultipartFile("datos", "", "application/json", json.writeValueAsBytes(datos)))
                .file(new MockMultipartFile("recibo", "recibo.pdf", "application/pdf", PDF));
    }
}
