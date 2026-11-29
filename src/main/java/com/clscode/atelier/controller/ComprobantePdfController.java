package com.clscode.atelier.controller;

import com.clscode.atelier.dto.ComprobantePdf;
import com.clscode.atelier.security.AuthUser;
import com.clscode.atelier.service.ComprobantePdfService;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** PDF del comprobante: dueño y mecánico. No incluye costos del taller. */
@RestController
@RequestMapping("/api/facturas")
public class ComprobantePdfController {

    private final ComprobantePdfService pdfService;

    public ComprobantePdfController(ComprobantePdfService pdfService) {
        this.pdfService = pdfService;
    }

    /**
     * Devuelve el PDF de una factura GENERADA o ANULADA (409 si sigue abierta).
     * Requiere el token en el encabezado Authorization, así que la app debe pedirlo y luego mostrarlo o compartirlo.
     */
    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> descargar(@Parameter(hidden = true) @AuthenticationPrincipal AuthUser actor,
                                            @PathVariable String id) {
        ComprobantePdf pdf = pdfService.generar(actor, id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(pdf.nombreArchivo()).build().toString())
                .body(pdf.contenido());
    }
}
