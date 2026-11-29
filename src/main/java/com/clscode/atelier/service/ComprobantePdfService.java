package com.clscode.atelier.service;

import com.clscode.atelier.dto.ComprobantePdf;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.EstadoFactura;
import com.clscode.atelier.model.Factura;
import com.clscode.atelier.model.Taller;
import com.clscode.atelier.pdf.ComprobantePdfRenderer;
import com.clscode.atelier.repository.FacturaRepository;
import com.clscode.atelier.repository.TallerRepository;
import com.clscode.atelier.security.AuthUser;
import org.springframework.stereotype.Service;

import java.util.Locale;

/** Genera el comprobante en PDF de una factura generada o anulada. Un borrador no tiene PDF. */
@Service
public class ComprobantePdfService {

    private final FacturaRepository facturaRepository;
    private final TallerRepository tallerRepository;

    public ComprobantePdfService(FacturaRepository facturaRepository, TallerRepository tallerRepository) {
        this.facturaRepository = facturaRepository;
        this.tallerRepository = tallerRepository;
    }

    public ComprobantePdf generar(AuthUser actor, String facturaId) {
        Factura factura = facturaRepository.findByIdAndTallerId(facturaId, actor.tallerId())
                .orElseThrow(() -> ApiException.noEncontrado("Factura no encontrada."));
        if (factura.getEstado() == EstadoFactura.ABIERTA) {
            throw ApiException.conflicto("El PDF solo está disponible cuando la factura está generada. Genérala primero.");
        }
        Taller taller = tallerRepository.findById(actor.tallerId())
                .orElseThrow(() -> ApiException.noEncontrado("Taller no encontrado."));

        byte[] contenido = ComprobantePdfRenderer.generar(taller, factura);
        String nombre = String.format(Locale.ROOT, "comprobante-%06d.pdf", factura.getNumero());
        return new ComprobantePdf(contenido, nombre);
    }
}
