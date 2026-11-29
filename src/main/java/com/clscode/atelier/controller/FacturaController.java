package com.clscode.atelier.controller;

import com.clscode.atelier.dto.AnularFacturaRequest;
import com.clscode.atelier.dto.ClienteRequest;
import com.clscode.atelier.dto.CrearFacturaRequest;
import com.clscode.atelier.dto.FacturaResponse;
import com.clscode.atelier.dto.FacturaResumenResponse;
import com.clscode.atelier.dto.ItemAdicionalRequest;
import com.clscode.atelier.dto.ItemRepuestoRequest;
import com.clscode.atelier.dto.ItemServicioRequest;
import com.clscode.atelier.dto.PaginaResponse;
import com.clscode.atelier.dto.PagoRequest;
import com.clscode.atelier.model.EstadoFactura;
import com.clscode.atelier.security.AuthUser;
import com.clscode.atelier.service.FacturaService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Comprobantes del taller. Dueño y mecánico los manejan; solo el dueño anula y solo él ve los costos. */
@RestController
@RequestMapping("/api/facturas")
public class FacturaController {

    private final FacturaService facturaService;

    public FacturaController(FacturaService facturaService) {
        this.facturaService = facturaService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FacturaResponse crear(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                 @Valid @RequestBody CrearFacturaRequest request) {
        return facturaService.crear(actor, request);
    }

    /**
     * Historial paginado (más recientes primero). Filtros opcionales: estado (ABIERTA, GENERADA, ANULADA),
     * placa (prefijo) y desde/hasta (fecha de creación, formato AAAA-MM-DD, ambos inclusivos).
     * pagina empieza en 0; tamano por defecto 20, máximo 100.
     */
    @GetMapping
    public PaginaResponse<FacturaResumenResponse> listar(
            @Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
            @RequestParam(required = false) EstadoFactura estado,
            @RequestParam(required = false) String placa,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamano) {
        return facturaService.listar(actor, estado, placa, desde, hasta, pagina, tamano);
    }

    @GetMapping("/numero/{numero}")
    public FacturaResponse obtenerPorNumero(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                            @PathVariable long numero) {
        return facturaService.obtenerPorNumero(actor, numero);
    }

    @GetMapping("/{id}")
    public FacturaResponse obtener(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                   @PathVariable String id) {
        return facturaService.obtener(actor, id);
    }

    @PutMapping("/{id}/cliente")
    public FacturaResponse guardarCliente(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                          @PathVariable String id,
                                          @Valid @RequestBody ClienteRequest request) {
        return facturaService.guardarCliente(actor, id, request);
    }

    @PostMapping("/{id}/items/servicios")
    @ResponseStatus(HttpStatus.CREATED)
    public FacturaResponse agregarServicio(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                           @PathVariable String id,
                                           @Valid @RequestBody ItemServicioRequest request) {
        return facturaService.agregarServicio(actor, id, request);
    }

    @PostMapping("/{id}/items/repuestos")
    @ResponseStatus(HttpStatus.CREATED)
    public FacturaResponse agregarRepuesto(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                           @PathVariable String id,
                                           @Valid @RequestBody ItemRepuestoRequest request) {
        return facturaService.agregarRepuesto(actor, id, request);
    }

    @PostMapping("/{id}/items/adicionales")
    @ResponseStatus(HttpStatus.CREATED)
    public FacturaResponse agregarAdicional(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                            @PathVariable String id,
                                            @Valid @RequestBody ItemAdicionalRequest request) {
        return facturaService.agregarAdicional(actor, id, request);
    }

    @DeleteMapping("/{id}/items/{itemId}")
    public FacturaResponse quitarItem(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                      @PathVariable String id,
                                      @PathVariable String itemId) {
        return facturaService.quitarItem(actor, id, itemId);
    }

    @PostMapping("/{id}/generar")
    public FacturaResponse generar(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                   @PathVariable String id) {
        return facturaService.generar(actor, id);
    }

    @PostMapping("/{id}/anular")
    @PreAuthorize("hasRole('DUENO')")
    public FacturaResponse anular(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                  @PathVariable String id,
                                  @Valid @RequestBody AnularFacturaRequest request) {
        return facturaService.anular(actor, id, request.motivo());
    }

    /** Marca la factura como pagada (pagada=true) o pendiente (pagada=false, solo dueño). */
    @PutMapping("/{id}/pago")
    public FacturaResponse registrarPago(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                         @PathVariable String id,
                                         @Valid @RequestBody PagoRequest request) {
        return facturaService.registrarPago(actor, id, request.pagada());
    }

    /** Descarta un borrador (factura ABIERTA). */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void descartar(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                          @PathVariable String id) {
        facturaService.descartar(actor, id);
    }
}
