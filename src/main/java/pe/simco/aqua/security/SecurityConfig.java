package pe.simco.aqua.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import pe.simco.aqua.config.SimcoProperties;
import pe.simco.aqua.exception.CodigoError;
import pe.simco.aqua.exception.ErrorRespuesta;

/** Matriz rol-endpoint: docs/contrato-api.md. */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, SimcoProperties props, ObjectMapper json) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(c -> c.configurationSource(cors(props)))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                        .requestMatchers("/public/**", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/catalogos/**", "/archivos/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/dashboard/**").hasAnyRole("ADMIN", "JUEZ", "ORGANIZADOR")
                        .requestMatchers("/inscripciones/**", "/lista-largada", "/correos", "/participantes/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/dispositivos/lecturas").permitAll()
                        .requestMatchers(HttpMethod.GET, "/competicion", "/competicion/**")
                        .hasAnyRole("ADMIN", "ORGANIZADOR", "JUEZ")
                        .requestMatchers("/rutas/**", "/distancias/**", "/supervision/**", "/competicion/**", "/posiciones/**", "/alertas/**")
                        .hasAnyRole("ADMIN", "ORGANIZADOR")
                        .requestMatchers("/dispositivos", "/gps/**", "/asignaciones/**")
                        .hasAnyRole("ADMIN", "ORGANIZADOR")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .bearerTokenResolver(soloRutasProtegidas())
                        .jwt(j -> j.jwtAuthenticationConverter(conversorRoles()))
                        .authenticationEntryPoint((req, res, e) -> escribir(res, json, CodigoError.NO_AUTENTICADO,
                                "Tu sesión no es válida o expiró. Inicia sesión de nuevo."))
                        .accessDeniedHandler((req, res, e) -> escribir(res, json, CodigoError.ACCESO_DENEGADO,
                                "No tienes permiso para realizar esta acción.")))
                .exceptionHandling(h -> h
                        .authenticationEntryPoint((req, res, e) -> escribir(res, json, CodigoError.NO_AUTENTICADO,
                                "Inicia sesión para continuar."))
                        .accessDeniedHandler((req, res, e) -> escribir(res, json, CodigoError.ACCESO_DENEGADO,
                                "No tienes permiso para realizar esta acción.")))
                .addFilterAfter(new LimitePeticionesFilter(props.limitePorMinuto(), json), CorsFilter.class);
        return http.build();
    }

    /** El interceptor del front envía el token siempre: en rutas públicas se ignora aunque haya vencido. */
    private BearerTokenResolver soloRutasProtegidas() {
        var base = new DefaultBearerTokenResolver();
        return (HttpServletRequest req) -> {
            String ruta = req.getRequestURI().substring(req.getContextPath().length());
            boolean publica = ruta.startsWith("/public/") || ruta.startsWith("/catalogos/") || ruta.equals("/dispositivos/lecturas")
                    || ruta.startsWith("/archivos/") || ruta.equals("/auth/login");
            return publica ? null : base.resolve(req);
        };
    }

    private JwtAuthenticationConverter conversorRoles() {
        var autoridades = new JwtGrantedAuthoritiesConverter();
        autoridades.setAuthoritiesClaimName("rol");
        autoridades.setAuthorityPrefix("ROLE_");
        var conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(autoridades);
        return conversor;
    }

    private static void escribir(HttpServletResponse res, ObjectMapper json, CodigoError codigo, String mensaje)
            throws IOException {
        res.setStatus(codigo.status());
        res.setContentType("application/json");
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        json.writeValue(res.getWriter(), ErrorRespuesta.de(codigo, mensaje, null));
    }

    private CorsConfigurationSource cors(SimcoProperties props) {
        var config = new CorsConfiguration();
        config.setAllowedOrigins(props.corsOrigenes());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        var fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/**", config);
        return fuente;
    }

    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    JwtEncoder jwtEncoder(SimcoProperties props) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(clave(props)));
    }

    @Bean
    JwtDecoder jwtDecoder(SimcoProperties props) {
        return NimbusJwtDecoder.withSecretKey(clave(props)).macAlgorithm(MacAlgorithm.HS256).build();
    }

    private SecretKeySpec clave(SimcoProperties props) {
        byte[] bytes = props.jwt().secreto().getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) throw new IllegalStateException("JWT_SECRET debe tener al menos 32 bytes.");
        return new SecretKeySpec(bytes, "HmacSHA256");
    }
}
