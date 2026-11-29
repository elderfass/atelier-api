package com.clscode.atelier.service;

import com.clscode.atelier.dto.FacturaResumenResponse;
import com.clscode.atelier.dto.PaginaResponse;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.EstadoFactura;
import com.clscode.atelier.model.Factura;
import com.clscode.atelier.model.Rol;
import com.clscode.atelier.model.VehiculoFactura;
import com.clscode.atelier.repository.FacturaBusquedaRepository;
import com.clscode.atelier.repository.FacturaRepository;
import com.clscode.atelier.security.AuthUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FacturaHistorialTest {

    @Mock
    private FacturaRepository facturaRepository;
    @Mock
    private FacturaBusquedaRepository busquedaRepository;
    @Mock
    private ConsecutivoService consecutivoService;

    private FacturaService service;

    private final AuthUser mecanico = new AuthUser("u2", "t1", "carlos", Rol.MECANICO);

    @BeforeEach
    void preparar() {
        service = new FacturaService(facturaRepository, busquedaRepository, consecutivoService);
        when(busquedaRepository.buscar(any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenAnswer(inv -> new PageImpl<Factura>(List.of(), inv.getArgument(5), 0));
    }

    private ArgumentCaptor<Pageable> capturarPagina() {
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(busquedaRepository).buscar(any(), any(), any(), any(), any(), captor.capture());
        return captor;
    }

    @Test
    void devuelveLaPaginaConSusTotales() {
        Factura f = new Factura();
        f.setId("f1");
        f.setNumero(5L);
        f.setEstado(EstadoFactura.GENERADA);
        f.setTotal(120_000L);
        VehiculoFactura v = new VehiculoFactura();
        v.setPlaca("ABC123");
        f.setVehiculo(v);
        when(busquedaRepository.buscar(any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenAnswer(inv -> new PageImpl<Factura>(List.of(f), inv.getArgument(5), 41));

        PaginaResponse<FacturaResumenResponse> pagina =
                service.listar(mecanico, null, null, null, null, 1, 20);

        assertEquals(1, pagina.contenido().size());
        assertEquals("ABC123", pagina.contenido().get(0).placa());
        assertEquals(1, pagina.pagina());
        assertEquals(20, pagina.tamano());
        assertEquals(41L, pagina.totalElementos());
        assertEquals(3, pagina.totalPaginas());
    }

    @Test
    void limitaElTamanoDePaginaYNoAceptaPaginasNegativas() {
        service.listar(mecanico, null, null, null, null, -5, 500);

        Pageable pageable = capturarPagina().getValue();
        assertEquals(100, pageable.getPageSize());
        assertEquals(0, pageable.getPageNumber());
    }

    @Test
    void unTamanoCeroSeCorrigeAUno() {
        service.listar(mecanico, null, null, null, null, 0, 0);

        assertEquals(1, capturarPagina().getValue().getPageSize());
    }

    @Test
    void convierteLasFechasAHoraDeColombiaConHastaInclusivo() {
        service.listar(mecanico, null, null,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), 0, 20);

        ArgumentCaptor<Instant> desde = ArgumentCaptor.forClass(Instant.class);
        ArgumentCaptor<Instant> hasta = ArgumentCaptor.forClass(Instant.class);
        verify(busquedaRepository).buscar(eq("t1"), any(), any(),
                desde.capture(), hasta.capture(), any(Pageable.class));
        assertEquals(Instant.parse("2026-11-01T05:00:00Z"), desde.getValue());
        assertEquals(Instant.parse("2026-12-01T05:00:00Z"), hasta.getValue());
    }

    @Test
    void limpiaLaPlacaDelFiltro() {
        service.listar(mecanico, null, " abc-1.* ", null, null, 0, 20);

        ArgumentCaptor<String> placa = ArgumentCaptor.forClass(String.class);
        verify(busquedaRepository).buscar(eq("t1"), any(), placa.capture(), any(), any(), any(Pageable.class));
        assertEquals("ABC1", placa.getValue());
    }

    @Test
    void rechazaUnRangoDeFechasInvertido() {
        ApiException ex = assertThrows(ApiException.class, () -> service.listar(mecanico, null, null,
                LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 1), 0, 20));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }
}
