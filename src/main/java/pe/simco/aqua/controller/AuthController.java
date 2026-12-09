package pe.simco.aqua.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import pe.simco.aqua.dto.LoginRequest;
import pe.simco.aqua.dto.LoginRespuesta;
import pe.simco.aqua.service.AuthService;

@RestController
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/auth/login")
    LoginRespuesta login(@Valid @RequestBody LoginRequest req) {
        return auth.login(req.email(), req.password());
    }
}
