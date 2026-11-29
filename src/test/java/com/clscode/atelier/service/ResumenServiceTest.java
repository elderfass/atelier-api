package com.clscode.atelier.service;

import com.clscode.atelier.dto.PeriodoResumen;
import com.clscode.atelier.dto.ResumenResponse;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.EstadoFactura;
import com.clscode.atelier.model.Factura;
import com.clscode.atelier.model.ItemFactura;
import com.clscode.atelier.model.Rol;
import com.clscode.atelier.model.TipoItem;
import com.clscode.atelier.repository.FacturaBusquedaRepository;
import com.clscode.atelier.security.AuthUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ResumenServiceTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");

    @Mock
    private FacturaBusquedaRepository repository;

    private ResumenService service;

    private final AuthUser dueno = new AuthUser("u1", "t1", "juan", Rol.DUENO);

    @BeforeEach
    void preparar() {
        service = new ResumenService(repository);
    }

    // ---------------------------------------------------------------- ayudas

    private static Instant instante(int anio, int mes, int dia, int hora, int minuto) {
        return LocalDateTime.of(anio, mes, dia, hora, minuto).atZone(BOGOTA).toInstant();
    }

    private static ItemFactura item(TipoItem tipo, String descripcion, int cantidad, long precio, Long costo) {
        ItemFactura i = new ItemFactura();
        i.setTipo(tipo);
        i.setDescripcion(descripcion);
        i.setCantidad(cantidad);
        i.setPrecioUnitario(precio);
        i.setSubtotal(cantidad * precio);
        i.setCostoTaller(costo);
        return i;
    }

    private static Factura factura(EstadoFactura estado, Instant generadaEn, ItemFactura... items) {
        Factura f = new Factura();
        f.setTallerId("t1");
        f.setEstado(estado);
        f.setGeneradaEn(generadaEn);
        long total = 0;
        for (ItemFactura i : items) {
            f.getItems().add(i);
            total += i.getSubtotal();
        }
        f.setTotal(total);
        return f;
    }

    private void devuelve(Factura... facturas) {
        when(repository.generadasEntre(eq("t1"), any(Instant.class), any(Instant.class), anyInt()))
                .thenReturn(List.of(facturas));
    }

    private ResumenResponse resumenDeNoviembre() {
        return service.resumir(dueno, PeriodoResumen.MES, LocalDate.of(2026, 11, 15), null, null);
    }

    private static ApiException error(Runnable accion) {
        return assertThrows(ApiException.class, accion::run);
    }

    // ---------------------------------------------------------------- totales

    @Test
    void separaLasAnuladasDelTotalFacturado() {
        devuelve(
                factura(EstadoFactura.GENERADA, instante(2026, 11, 3, 10, 0),
                        item(TipoItem.SERVICIO, "Alineación", 2, 50_000L, null)),
                factura(EstadoFactura.GENERADA, instante(2026, 11, 4, 11, 0),
                        item(TipoItem.REPUESTO, "Filtro", 1, 50_000L, 30_000L)),
                factura(EstadoFactura.ANULADA, instante(2026, 11, 5, 9, 0),
                        item(TipoItem.ADICIONAL, "Domicilio", 1, 40_000L, null)));

        ResumenResponse res = resumenDeNoviembre();

        assertEquals(2, res.facturasGeneradas());
        assertEquals(150_000L, res.totalFacturado());
        assertEquals(75_000L, res.promedioPorFactura());
        assertEquals(1, res.facturasAnuladas());
        assertEquals(40_000L, res.totalAnulado());
    }

    @Test
    void sumaIngresosPorTipoYCantidadDeServicios() {
        devuelve(factura(EstadoFactura.GENERADA, instante(2026, 11, 3, 10, 0),
                item(TipoItem.SERVICIO, "Alineación", 2, 50_000L, null),
                item(TipoItem.REPUESTO, "Filtro", 3, 10_000L, 6_000L),
                item(TipoItem.ADICIONAL, "Domicilio", 1, 8_000L, null)));

        ResumenResponse res = resumenDeNoviembre();

        assertEquals(2, res.cantidadServicios());
        assertEquals(100_000L, res.ingresosServicios());
        assertEquals(30_000L, res.ingresosRepuestos());
        assertEquals(8_000L, res.ingresosAdicionales());
    }

    @Test
    void laUtilidadSoloCuentaRepuestosConCostoYAvisaLosQueNo() {
        devuelve(factura(EstadoFactura.GENERADA, instante(2026, 11, 3, 10, 0),
                item(TipoItem.REPUESTO, "Filtro", 2, 15_000L, 9_000L),
                item(TipoItem.REPUESTO, "Bujía", 4, 5_000L, null)));

        ResumenResponse res = resumenDeNoviembre();

        assertEquals(12_000L, res.utilidadRepuestos());
        assertEquals(1, res.repuestosSinCosto());
    }

    @Test
    void sinFacturasTodoEsCeroYNoHayDivisionPorCero() {
        devuelve();

        ResumenResponse res = resumenDeNoviembre();

        assertEquals(0, res.facturasGeneradas());
        assertEquals(0L, res.promedioPorFactura());
        assertEquals(0L, res.totalFacturado());
        assertEquals(0, res.serviciosMasPedidos().size());
    }

    // ---------------------------------------------------------------- más pedidos

    @Test
    void agrupaLosServiciosSinImportarMayusculasYOrdenaPorCantidad() {
        devuelve(
                factura(EstadoFactura.GENERADA, instante(2026, 11, 3, 10, 0),
                        item(TipoItem.SERVICIO, "Alineación", 2, 50_000L, null),
                        item(TipoItem.SERVICIO, "Balanceo", 1, 30_000L, null)),
                factura(EstadoFactura.GENERADA, instante(2026, 11, 4, 10, 0),
                        item(TipoItem.SERVICIO, "alineación ", 1, 50_000L, null)));

        ResumenResponse res = resumenDeNoviembre();

        assertEquals(2, res.serviciosMasPedidos().size());
        assertEquals("Alineación", res.serviciosMasPedidos().get(0).descripcion());
        assertEquals(3, res.serviciosMasPedidos().get(0).cantidad());
        assertEquals(150_000L, res.serviciosMasPedidos().get(0).ingresos());
        assertEquals("Balanceo", res.serviciosMasPedidos().get(1).descripcion());
    }

    @Test
    void elRankingMuestraComoMaximoCincoServicios() {
        List<ItemFactura> items = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            items.add(item(TipoItem.SERVICIO, "Servicio " + i, 1, 10_000L, null));
        }
        devuelve(factura(EstadoFactura.GENERADA, instante(2026, 11, 3, 10, 0), items.toArray(new ItemFactura[0])));

        assertEquals(5, resumenDeNoviembre().serviciosMasPedidos().size());
    }

    // ---------------------------------------------------------------- por día y zona horaria

    @Test
    void elDesgloseIncluyeTodosLosDiasYUsaLaHoraDeColombia() {
        // 23:30 del 30 de noviembre en Bogotá ya es 1 de diciembre en UTC: debe contar como 30 de noviembre.
        devuelve(factura(EstadoFactura.GENERADA, instante(2026, 11, 30, 23, 30),
                item(TipoItem.ADICIONAL, "Domicilio", 1, 10_000L, null)));

        ResumenResponse res = resumenDeNoviembre();

        assertEquals(30, res.porDia().size());
        assertEquals(LocalDate.of(2026, 11, 30), res.porDia().get(29).fecha());
        assertEquals(1, res.porDia().get(29).facturas());
        assertEquals(10_000L, res.porDia().get(29).total());
        assertEquals(0, res.porDia().get(0).facturas());
    }

    // ---------------------------------------------------------------- períodos

    @Test
    void elMesVaDelPrimeroAlUltimoDiaConLimitesEnHoraDeColombia() {
        devuelve();

        ResumenResponse res = resumenDeNoviembre();

        assertEquals(LocalDate.of(2026, 11, 1), res.desde());
        assertEquals(LocalDate.of(2026, 11, 30), res.hasta());
        assertEquals("America/Bogota", res.zonaHoraria());

        ArgumentCaptor<Instant> desde = ArgumentCaptor.forClass(Instant.class);
        ArgumentCaptor<Instant> hasta = ArgumentCaptor.forClass(Instant.class);
        verify(repository).generadasEntre(eq("t1"), desde.capture(), hasta.capture(), anyInt());
        assertEquals(Instant.parse("2026-11-01T05:00:00Z"), desde.getValue());
        assertEquals(Instant.parse("2026-12-01T05:00:00Z"), hasta.getValue());
    }

    @Test
    void laSemanaVaDeLunesADomingo() {
        devuelve();

        // 25 de noviembre de 2026 es miércoles.
        ResumenResponse res = service.resumir(dueno, PeriodoResumen.SEMANA, LocalDate.of(2026, 11, 25), null, null);

        assertEquals(LocalDate.of(2026, 11, 23), res.desde());
        assertEquals(LocalDate.of(2026, 11, 29), res.hasta());
        assertEquals(7, res.porDia().size());
    }

    @Test
    void aceptaUnRangoPersonalizado() {
        devuelve();

        ResumenResponse res = service.resumir(dueno, null, null,
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 15));

        assertEquals(LocalDate.of(2026, 10, 1), res.desde());
        assertEquals(LocalDate.of(2026, 10, 15), res.hasta());
        assertEquals(15, res.porDia().size());
    }

    // ---------------------------------------------------------------- validaciones

    @Test
    void rechazaCombinacionesInvalidasDeParametros() {
        LocalDate a = LocalDate.of(2026, 10, 1);
        LocalDate b = LocalDate.of(2026, 10, 15);

        assertEquals(HttpStatus.BAD_REQUEST,
                error(() -> service.resumir(dueno, PeriodoResumen.MES, null, a, b)).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST,
                error(() -> service.resumir(dueno, null, null, a, null)).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST,
                error(() -> service.resumir(dueno, null, null, b, a)).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST,
                error(() -> service.resumir(dueno, null, null, a, a.plusDays(400))).getStatus());
    }

    @Test
    void rechazaUnPeriodoConDemasiadasFacturas() {
        List<Factura> muchas = new ArrayList<>();
        for (int i = 0; i <= ResumenService.MAX_FACTURAS; i++) {
            muchas.add(new Factura());
        }
        when(repository.generadasEntre(eq("t1"), any(Instant.class), any(Instant.class), anyInt()))
                .thenReturn(muchas);

        ApiException ex = error(this::resumenDeNoviembre);

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void calculaLoPorCobrarConLasFacturasSinPago() {
        Factura pagada = factura(EstadoFactura.GENERADA, instante(2026, 11, 3, 10, 0),
                item(TipoItem.SERVICIO, "Alineación", 1, 50_000L, null));
        pagada.setPagadaEn(instante(2026, 11, 3, 12, 0));
        Factura pendiente1 = factura(EstadoFactura.GENERADA, instante(2026, 11, 4, 10, 0),
                item(TipoItem.SERVICIO, "Balanceo", 1, 30_000L, null));
        Factura pendiente2 = factura(EstadoFactura.GENERADA, instante(2026, 11, 5, 10, 0),
                item(TipoItem.REPUESTO, "Filtro", 1, 20_000L, null));
        devuelve(pagada, pendiente1, pendiente2);

        ResumenResponse res = resumenDeNoviembre();

        assertEquals(50_000L, res.totalPorCobrar());
        assertEquals(2, res.facturasPendientesPago());
        assertEquals(100_000L, res.totalFacturado());
    }
}
