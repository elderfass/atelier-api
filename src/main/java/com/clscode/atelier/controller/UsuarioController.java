package com.clscode.atelier.controller;

import com.clscode.atelier.dto.ActivoRequest;
import com.clscode.atelier.dto.CrearUsuarioRequest;
import com.clscode.atelier.dto.RestablecerContrasenaRequest;
import com.clscode.atelier.dto.UsuarioResponse;
import com.clscode.atelier.security.AuthUser;
import com.clscode.atelier.service.UsuarioService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("hasRole('DUENO')")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse crear(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                 @Valid @RequestBody CrearUsuarioRequest request) {
        return usuarioService.crearMecanico(actor, request);
    }

    @GetMapping
    public List<UsuarioResponse> listar(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor) {
        return usuarioService.listar(actor);
    }

    @PatchMapping("/{id}/activo")
    public UsuarioResponse cambiarActivo(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                         @PathVariable String id,
                                         @Valid @RequestBody ActivoRequest request) {
        return usuarioService.cambiarActivo(actor, id, request.activo());
    }

    @PutMapping("/{id}/contrasena")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restablecerContrasena(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                      @PathVariable String id,
                                      @Valid @RequestBody RestablecerContrasenaRequest request) {
        usuarioService.restablecerContrasena(actor, id, request.contrasenaNueva());
    }
}
