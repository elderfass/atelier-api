package com.clscode.atelier.controller;

import com.clscode.atelier.dto.TallerRequest;
import com.clscode.atelier.dto.TallerResponse;
import com.clscode.atelier.security.AuthUser;
import com.clscode.atelier.service.TallerService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/taller")
public class TallerController {

    private final TallerService tallerService;

    public TallerController(TallerService tallerService) {
        this.tallerService = tallerService;
    }

    /** Cualquier usuario del taller puede ver el perfil (el mecánico lo necesita para mostrar el comprobante). */
    @GetMapping
    public TallerResponse obtener(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor) {
        return tallerService.obtener(actor);
    }

    @PutMapping
    @PreAuthorize("hasRole('DUENO')")
    public TallerResponse actualizar(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                     @Valid @RequestBody TallerRequest request) {
        return tallerService.actualizar(actor, request);
    }
}
