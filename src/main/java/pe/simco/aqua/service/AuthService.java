package pe.simco.aqua.service;

import java.time.Instant;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import pe.simco.aqua.config.SimcoProperties;
import pe.simco.aqua.dto.LoginRespuesta;
import pe.simco.aqua.entity.Usuario;
import pe.simco.aqua.exception.ApiException;
import pe.simco.aqua.exception.CodigoError;
import pe.simco.aqua.mapper.Mapper;
import pe.simco.aqua.repository.UsuarioRepository;

@Service
public class AuthService {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwt;
    private final SimcoProperties props;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtEncoder jwt, SimcoProperties props) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
        this.props = props;
    }

    public LoginRespuesta login(String email, String password) {
        Usuario u = usuarios.findByEmail(email)
                .filter(Usuario::isActivo)
                .filter(x -> encoder.matches(password, x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(CodigoError.CREDENCIALES_INVALIDAS,
                        "Credenciales incorrectas. Verifica tu email y contraseña."));
        Instant ahora = Instant.now();
        var claims = JwtClaimsSet.builder()
                .subject(u.getId())
                .claim("rol", u.getRol())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(props.jwt().expiracion()))
                .build();
        String token = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new LoginRespuesta(token, Mapper.dto(u));
    }
}
