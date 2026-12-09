package pe.simco.aqua.integracion;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.net.URI;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;

/** HU-02, HU-04 y dashboard. */
class GestionTest extends IntegracionBase {
    @Test
    void aprobarEnviaCorreoYEsDefinitivo() throws Exception {
        String admin = admin();
        mvc.perform(post("/inscripciones/i06/aprobar").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inscripcion.estado").value("APROBADA"))
                .andExpect(jsonPath("$.inscripcion.revisadoPorId").value("u1"))
                .andExpect(jsonPath("$.correo.asunto").value(
                        "Inscripción confirmada · III Copa Laguna de Paca · N.° LP26-0006"));
        verify(mail).send(any(SimpleMailMessage.class));
        mvc.perform(post("/inscripciones/i06/aprobar").header("Authorization", admin))
                .andExpect(jsonPath("$.codigo").value("TRANSICION_INVALIDA"));
        assertEquals(13, obtener("/correos", admin).size());
    }

    @Test
    void elFalloDeCorreoNoPierdeLaAprobacion() throws Exception {
        doThrow(new MailSendException("sin servidor")).when(mail).send(any(SimpleMailMessage.class));
        mvc.perform(post("/inscripciones/i06/aprobar").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inscripcion.estado").value("APROBADA"));
    }

    @Test
    void rechazarYReabrirPidiendoCupo() throws Exception {
        String admin = admin();
        mvc.perform(post("/inscripciones/i16/rechazar").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"  \"}"))
                .andExpect(jsonPath("$.codigo").value("MOTIVO_REQUERIDO"));
        mvc.perform(post("/inscripciones/i16/rechazar").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Recibo ilegible.\"}"))
                .andExpect(jsonPath("$.estado").value("RECHAZADA"));
        mvc.perform(registrarPublico(registro("80000001", "1995-06-15", "d5k"))).andExpect(status().isCreated());
        var reabrir = multipart("/inscripciones/i16/recibo")
                .file(new org.springframework.mock.web.MockMultipartFile("recibo", "r.pdf", "application/pdf", PDF));
        reabrir.with(r -> {
            r.setMethod("PUT");
            return r;
        });
        mvc.perform(reabrir.header("Authorization", admin)).andExpect(jsonPath("$.codigo").value("CUPO_AGOTADO"));
    }

    @Test
    void listaDeLargadaYReciboFirmado() throws Exception {
        String admin = admin();
        int filas = 0;
        for (var grupo : obtener("/lista-largada", admin)) filas += grupo.get("filas").size();
        assertEquals(12, filas);
        var url = URI.create(obtener("/inscripciones/i01", admin).at("/reciboPago/url").asText());
        String ruta = url.getPath().substring("/api".length());
        mvc.perform(get(ruta + "?" + url.getQuery())).andExpect(status().isOk());
        mvc.perform(get(ruta + "?expira=9999999999&firma=falsa")).andExpect(status().isNotFound());
    }

    @Test
    void gpsUnoAUnoYDashboard() throws Exception {
        String admin = admin();
        var resumen = obtener("/dashboard/resumen", admin);
        assertEquals(24, resumen.get("totalParticipantes").asInt());
        assertEquals(12, resumen.at("/inscripcionesPorEstado/APROBADA").asInt());
        assertEquals(22, resumen.get("cuposOcupados").asInt());
        assertEquals(294, resumen.get("cuposTotales").asInt());

        String cuerpo = "{\"participanteId\":\"p02\",\"dispositivoId\":\"gps03\"}";
        mvc.perform(post("/asignaciones").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andExpect(status().isCreated());
        mvc.perform(post("/asignaciones").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(jsonPath("$.codigo").value("GPS_PARTICIPANTE_YA_ASIGNADO"));
        mvc.perform(patch("/asignaciones/a01/liberar").header("Authorization", admin))
                .andExpect(status().isNoContent());
        assertEquals(24, obtener("/gps/candidatos", admin).size());
    }
}
