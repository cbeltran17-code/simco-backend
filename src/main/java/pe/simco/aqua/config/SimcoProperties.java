package pe.simco.aqua.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("simco")
public record SimcoProperties(Jwt jwt, Recibos recibos, List<String> corsOrigenes, Correo correo,
                              int limitePorMinuto, Rastreo rastreo) {
    public record Jwt(String secreto, Duration expiracion) { }

    public record Recibos(String carpeta, String urlPublica, String secretoFirma, Duration vigenciaUrl) { }

    public record Correo(String remitente) { }

    public record Rastreo(String clave) { }
}
