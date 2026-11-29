package com.clscode.atelier.controller;

import com.clscode.atelier.dto.AuthResponse;
import com.clscode.atelier.dto.CambiarContrasenaRequest;
import com.clscode.atelier.dto.LoginRequest;
import com.clscode.atelier.dto.RegistroTallerRequest;
import com.clscode.atelier.dto.UsuarioResponse;
import com.clscode.atelier.security.AuthUser;
import com.clscode.atelier.service.AuthService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registrar(@Valid @RequestBody RegistroTallerRequest request) {
        return authService.registrar(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UsuarioResponse me(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor) {
        return authService.perfil(actor);
    }

    @PutMapping("/cambiar-contrasena")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarContrasena(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                  @Valid @RequestBody CambiarContrasenaRequest request) {
        authService.cambiarContrasena(actor, request);
    }
}
