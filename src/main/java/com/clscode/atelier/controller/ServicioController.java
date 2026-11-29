package com.clscode.atelier.controller;

import com.clscode.atelier.dto.ActivoRequest;
import com.clscode.atelier.dto.ServicioRequest;
import com.clscode.atelier.dto.ServicioResponse;
import com.clscode.atelier.security.AuthUser;
import com.clscode.atelier.service.ServicioService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/servicios")
public class ServicioController {

    private final ServicioService servicioService;

    public ServicioController(ServicioService servicioService) {
        this.servicioService = servicioService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('DUENO')")
    public ServicioResponse crear(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                  @Valid @RequestBody ServicioRequest request) {
        return servicioService.crear(actor, request);
    }

    /** Todo el equipo puede listar. Solo el dueño obtiene los desactivados con incluirInactivos=true. */
    @GetMapping
    public List<ServicioResponse> listar(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                         @RequestParam(defaultValue = "false") boolean incluirInactivos) {
        return servicioService.listar(actor, incluirInactivos);
    }

    @GetMapping("/{id}")
    public ServicioResponse obtener(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                    @PathVariable String id) {
        return servicioService.obtener(actor, id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('DUENO')")
    public ServicioResponse actualizar(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                       @PathVariable String id,
                                       @Valid @RequestBody ServicioRequest request) {
        return servicioService.actualizar(actor, id, request);
    }

    @PatchMapping("/{id}/activo")
    @PreAuthorize("hasRole('DUENO')")
    public ServicioResponse cambiarActivo(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                          @PathVariable String id,
                                          @Valid @RequestBody ActivoRequest request) {
        return servicioService.cambiarActivo(actor, id, request.activo());
    }
}
