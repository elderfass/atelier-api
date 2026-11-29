package com.clscode.atelier.controller;

import com.clscode.atelier.dto.VehiculoRequest;
import com.clscode.atelier.dto.VehiculoResponse;
import com.clscode.atelier.security.AuthUser;
import com.clscode.atelier.service.VehiculoService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Dueño y mecánico pueden registrar y consultar vehículos: el mecánico los necesita al abrir una factura. */
@RestController
@RequestMapping("/api/vehiculos")
public class VehiculoController {

    private final VehiculoService vehiculoService;

    public VehiculoController(VehiculoService vehiculoService) {
        this.vehiculoService = vehiculoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehiculoResponse crear(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                  @Valid @RequestBody VehiculoRequest request) {
        return vehiculoService.crear(actor, request);
    }

    @GetMapping
    public List<VehiculoResponse> listar(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                         @RequestParam(required = false) String placa) {
        return vehiculoService.listar(actor, placa);
    }

    @GetMapping("/placa/{placa}")
    public VehiculoResponse buscarPorPlaca(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                           @PathVariable String placa) {
        return vehiculoService.buscarPorPlaca(actor, placa);
    }

    @GetMapping("/{id}")
    public VehiculoResponse obtener(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                    @PathVariable String id) {
        return vehiculoService.obtener(actor, id);
    }

    @PutMapping("/{id}")
    public VehiculoResponse actualizar(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                       @PathVariable String id,
                                       @Valid @RequestBody VehiculoRequest request) {
        return vehiculoService.actualizar(actor, id, request);
    }
}
