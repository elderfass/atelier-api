package com.clscode.atelier.controller;

import com.clscode.atelier.dto.PeriodoResumen;
import com.clscode.atelier.dto.ResumenResponse;
import com.clscode.atelier.security.AuthUser;
import com.clscode.atelier.service.ResumenService;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Resúmenes del negocio: solo el dueño. */
@RestController
@RequestMapping("/api/resumenes")
@PreAuthorize("hasRole('DUENO')")
public class ResumenController {

    private final ResumenService resumenService;

    public ResumenController(ResumenService resumenService) {
        this.resumenService = resumenService;
    }

    /**
     * Dos formas: periodo=SEMANA|MES (con fecha=AAAA-MM-DD opcional, por defecto hoy) o desde/hasta (máximo 366 días).
     * Sin parámetros devuelve el mes actual. La semana va de lunes a domingo.
     */
    @GetMapping
    public ResumenResponse resumir(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
            @RequestParam(required = false) PeriodoResumen periodo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return resumenService.resumir(actor, periodo, fecha, desde, hasta);
    }
}
