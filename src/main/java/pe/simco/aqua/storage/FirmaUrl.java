package pe.simco.aqua.storage;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
import pe.simco.aqua.config.SimcoProperties;

/** URL firmada (HMAC-SHA256) y de vida corta: el img del front no puede enviar Authorization. */
@Component
public class FirmaUrl {
    private final SimcoProperties.Recibos config;

    public FirmaUrl(SimcoProperties props) {
        this.config = props.recibos();
    }

    public String url(String inscripcionId, String clave) {
        long expira = Instant.now().plus(config.vigenciaUrl()).getEpochSecond();
        return config.urlPublica() + "/archivos/recibos/" + inscripcionId
                + "?expira=" + expira + "&firma=" + firmar(inscripcionId, clave, expira);
    }

    public boolean valida(String inscripcionId, String clave, long expira, String firma) {
        if (Instant.now().getEpochSecond() > expira || firma == null) return false;
        return MessageDigest.isEqual(firmar(inscripcionId, clave, expira).getBytes(StandardCharsets.UTF_8),
                firma.getBytes(StandardCharsets.UTF_8));
    }

    private String firmar(String inscripcionId, String clave, long expira) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(config.secretoFirma().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] bytes = mac.doFinal((inscripcionId + "|" + clave + "|" + expira).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
