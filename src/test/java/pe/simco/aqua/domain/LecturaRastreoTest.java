package pe.simco.aqua.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LecturaRastreoTest {
    @Test
    void leeParametros() {
        var l = LecturaRastreo.deParametros(Map.of("id", "GPS-003", "lat", "-11.74", "lon", "-75.5",
                "batt", "80", "timestamp", "1700000000"));
        assertThat(l.codigo()).isEqualTo("GPS-003");
        assertThat(l.latitud()).isEqualTo(-11.74);
        assertThat(l.bateria()).isEqualTo(80);
        assertThat(l.registradaEn()).isEqualTo(Instant.ofEpochSecond(1700000000));
    }

    @Test
    void leeJson() throws Exception {
        var l = LecturaRastreo.deJson(new ObjectMapper().readTree("""
                {"device_id":"GPS-003","location":{"timestamp":"2026-01-02T03:04:05.000Z",
                 "coords":{"latitude":-11.74,"longitude":-75.5,"accuracy":5},"battery":{"level":0.5}}}
                """));
        assertThat(l.codigo()).isEqualTo("GPS-003");
        assertThat(l.longitud()).isEqualTo(-75.5);
        assertThat(l.bateria()).isEqualTo(50);
        assertThat(l.registradaEn()).isEqualTo(Instant.parse("2026-01-02T03:04:05Z"));
    }
}
