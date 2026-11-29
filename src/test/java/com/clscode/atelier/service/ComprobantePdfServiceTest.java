package com.clscode.atelier.service;

import com.clscode.atelier.dto.ComprobantePdf;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.EstadoFactura;
import com.clscode.atelier.model.Factura;
import com.clscode.atelier.model.Rol;
import com.clscode.atelier.model.Taller;
import com.clscode.atelier.model.VehiculoFactura;
import com.clscode.atelier.repository.FacturaRepository;
import com.clscode.atelier.repository.TallerRepository;
import com.clscode.atelier.security.AuthUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ComprobantePdfServiceTest {

    @Mock
    private FacturaRepository facturaRepository;
    @Mock
    private TallerRepository tallerRepository;

    private ComprobantePdfService service;

    private final AuthUser mecanico = new AuthUser("u2", "t1", "carlos", Rol.MECANICO);

    @BeforeEach
    void preparar() {
        service = new ComprobantePdfService(facturaRepository, tallerRepository);
        Taller taller = new Taller();
        taller.setId("t1");
        taller.setNombre("Taller El Pistón");
        when(tallerRepository.findById("t1")).thenReturn(Optional.of(taller));
    }

    private Factura factura(EstadoFactura estado) {
        Factura f = new Factura();
        f.setId("f1");
        f.setTallerId("t1");
        f.setEstado(estado);
        f.setNumero(estado == EstadoFactura.ABIERTA ? null : 7L);
        f.setGeneradaEn(Instant.parse("2026-11-26T20:30:00Z"));
        VehiculoFactura v = new VehiculoFactura();
        v.setPlaca("ABC123");
        f.setVehiculo(v);
        when(facturaRepository.findByIdAndTallerId("f1", "t1")).thenReturn(Optional.of(f));
        return f;
    }

    @Test
    void generaElPdfDeUnaFacturaGeneradaConNombreDeArchivo() {
        factura(EstadoFactura.GENERADA);

        ComprobantePdf pdf = service.generar(mecanico, "f1");

        assertEquals("comprobante-000007.pdf", pdf.nombreArchivo());
        assertEquals("%PDF", new String(pdf.contenido(), 0, 4, StandardCharsets.US_ASCII));
    }

    @Test
    void tambienGeneraElPdfDeUnaFacturaAnulada() {
        factura(EstadoFactura.ANULADA);

        ComprobantePdf pdf = service.generar(mecanico, "f1");

        assertEquals("comprobante-000007.pdf", pdf.nombreArchivo());
    }

    @Test
    void unBorradorNoTienePdf() {
        factura(EstadoFactura.ABIERTA);

        ApiException ex = assertThrows(ApiException.class, () -> service.generar(mecanico, "f1"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void unaFacturaDeOtroTallerNoExiste() {
        ApiException ex = assertThrows(ApiException.class, () -> service.generar(mecanico, "ajena"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }
}
