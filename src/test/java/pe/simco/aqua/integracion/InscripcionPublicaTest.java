package pe.simco.aqua.integracion;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

/** HU-01, incluido el cupo con hilos simultáneos. */
class InscripcionPublicaTest extends IntegracionBase {
    @Test
    void registraYQuedaEnRevision() throws Exception {
        mvc.perform(registrarPublico(registro("80000001", "1995-06-15", "d1k")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("EN_REVISION"))
                .andExpect(jsonPath("$.numeroInscripcion").value("LP26-0025"))
                .andExpect(jsonPath("$.categoria.nombre").value("30-39 años"))
                .andExpect(jsonPath("$.reciboPago.url").exists());
    }

    @Test
    void reglasDeNegocio() throws Exception {
        mvc.perform(registrarPublico(registro("73456789", "1995-06-15", "d1k")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("DNI_DUPLICADO"));
        mvc.perform(registrarPublico(registro("80000001", "2014-11-16", "d1k")))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.codigo").value("EDAD_MINIMA"));
        mvc.perform(registrarPublico(registro("80000001", "2014-11-15", "d3k")))
                .andExpect(jsonPath("$.codigo").value("COMBINACION_NO_DISPONIBLE"));
        mvc.perform(registrarPublico(registro("80000001", "1995-06-15", "d5k")))
                .andExpect(jsonPath("$.codigo").value("CUPO_AGOTADO"));
    }

    @Test
    void reciboFalsoNoSeAceptaYNoCreaNada() throws Exception {
        var datos = json.writeValueAsBytes(registro("80000001", "1995-06-15", "d1k"));
        mvc.perform(multipart("/public/inscripciones")
                        .file(new MockMultipartFile("datos", "", "application/json", datos))
                        .file(new MockMultipartFile("recibo", "x.pdf", "application/pdf", "<svg/>".getBytes())))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.codigo").value("RECIBO_TIPO_INVALIDO"));
        mvc.perform(get("/public/inscripciones/dni-disponible").param("dni", "80000001"))
                .andExpect(jsonPath("$.disponible").value(true));
    }

    @Test
    void laUltimaPlazaNoSeSobrevendeConHilosSimultaneos() throws Exception {
        int hilos = 8;
        var pool = Executors.newFixedThreadPool(hilos);
        var salida = new CountDownLatch(1);
        var resultados = new ArrayList<Future<Integer>>();
        for (int n = 0; n < hilos; n++) {
            var peticion = registrarPublico(registro("8100000" + n, "1999-08-30", "d3k")); // 3 de 4 ocupadas
            resultados.add(pool.submit(() -> {
                salida.await();
                return mvc.perform(peticion).andReturn().getResponse().getStatus();
            }));
        }
        salida.countDown();
        int creadas = 0;
        int rechazadas = 0;
        for (var r : resultados) {
            int estado = r.get();
            if (estado == 201) creadas++;
            if (estado == 409) rechazadas++;
        }
        pool.shutdown();
        assertEquals(1, creadas);
        assertEquals(hilos - 1, rechazadas);
    }
}
