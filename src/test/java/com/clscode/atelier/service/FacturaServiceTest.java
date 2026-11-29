package com.clscode.atelier.service;

import com.clscode.atelier.dto.ClienteRequest;
import com.clscode.atelier.dto.CrearFacturaRequest;
import com.clscode.atelier.dto.FacturaResponse;
import com.clscode.atelier.dto.ItemAdicionalRequest;
import com.clscode.atelier.dto.ItemRepuestoRequest;
import com.clscode.atelier.dto.ItemServicioRequest;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.EstadoFactura;
import com.clscode.atelier.model.Factura;
import com.clscode.atelier.model.Rol;
import com.clscode.atelier.model.TipoVehiculo;
import com.clscode.atelier.model.VehiculoFactura;
import com.clscode.atelier.repository.FacturaBusquedaRepository;
import com.clscode.atelier.repository.FacturaRepository;
import com.clscode.atelier.security.AuthUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FacturaServiceTest {

    @Mock
    private FacturaRepository facturaRepository;
    @Mock
    private FacturaBusquedaRepository busquedaRepository;
    @Mock
    private ConsecutivoService consecutivoService;

    private FacturaService service;

    private final AuthUser dueno = new AuthUser("u1", "t1", "juan", Rol.DUENO);
    private final AuthUser mecanico = new AuthUser("u2", "t1", "carlos", Rol.MECANICO);
    private final AuthUser otroMecanico = new AuthUser("u3", "t1", "pedro", Rol.MECANICO);

    @BeforeEach
    void preparar() {
        service = new FacturaService(facturaRepository, busquedaRepository, consecutivoService);
        when(facturaRepository.save(any(Factura.class))).thenAnswer(inv -> {
            Factura f = inv.getArgument(0);
            if (f.getId() == null) {
                f.setId("f1");
            }
            return f;
        });
    }

    // ---------------------------------------------------------------- ayudas

    private Factura factura(EstadoFactura estado) {
        Factura f = new Factura();
        f.setId("f1");
        f.setTallerId("t1");
        f.setEstado(estado);
        f.setCreadaPorId("u2");
        f.setCreadaPor("carlos");
        VehiculoFactura v = new VehiculoFactura();
        v.setPlaca("ABC123");
        v.setMarca("Chevrolet");
        v.setTipo(TipoVehiculo.AUTOMOVIL);
        f.setVehiculo(v);
        when(facturaRepository.findByIdAndTallerId("f1", "t1")).thenReturn(Optional.of(f));
        return f;
    }

    private static ItemRepuestoRequest repuesto(int cantidad, long precio, Long costo) {
        return new ItemRepuestoRequest("Filtro de aceite", "Fram PH3593", cantidad, precio, costo);
    }

    private static ApiException error(Runnable accion) {
        return assertThrows(ApiException.class, accion::run);
    }

    // ---------------------------------------------------------------- crear

    @Test
    void creaUnaFacturaAbiertaConLosDatosDelVehiculoEscritosAhi() {
        FacturaResponse res = service.crear(mecanico, new CrearFacturaRequest(
                " abc-123 ", "  Chevrolet ", " Spark  GT ", 2015, TipoVehiculo.AUTOMOVIL, 85_000));

        assertEquals(EstadoFactura.ABIERTA, res.estado());
        assertNull(res.numero());
        assertEquals("ABC123", res.vehiculo().placa());
        assertEquals("Chevrolet", res.vehiculo().marca());
        assertEquals("Spark  GT", res.vehiculo().modelo());
        assertEquals(2015, res.vehiculo().anio());
        assertEquals(TipoVehiculo.AUTOMOVIL, res.vehiculo().tipo());
        assertEquals(85_000, res.kilometraje());
        assertEquals(0L, res.total());
        assertEquals("carlos", res.creadaPor());
    }

    @Test
    void elModeloYElAnioSonOpcionales() {
        FacturaResponse res = service.crear(mecanico, new CrearFacturaRequest(
                "ABC123", "Renault", "  ", null, TipoVehiculo.CAMIONETA, null));

        assertNull(res.vehiculo().modelo());
        assertNull(res.vehiculo().anio());
        assertNull(res.kilometraje());
    }

    @Test
    void rechazaUnaPlacaConFormatoInvalido() {
        ApiException ex = error(() -> service.crear(mecanico, new CrearFacturaRequest(
                "AB", "Renault", null, null, TipoVehiculo.AUTOMOVIL, null)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(facturaRepository, never()).save(any(Factura.class));
    }

    @Test
    void rechazaUnAnioPosteriorAlAnioSiguiente() {
        int futuro = java.time.Year.now().getValue() + 2;

        ApiException ex = error(() -> service.crear(mecanico, new CrearFacturaRequest(
                "ABC123", "Renault", null, futuro, TipoVehiculo.AUTOMOVIL, null)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    // ---------------------------------------------------------------- ítems y total

    @Test
    void unServicioSeEscribeEnLaFacturaConSuDescripcionYPrecio() {
        factura(EstadoFactura.ABIERTA);

        FacturaResponse res = service.agregarServicio(mecanico, "f1",
                new ItemServicioRequest("  Revisión   de frenos ", 2, 40_000L));

        assertEquals(1, res.items().size());
        assertEquals("Revisión de frenos", res.items().get(0).descripcion());
        assertEquals(40_000L, res.items().get(0).precioUnitario());
        assertEquals(2, res.items().get(0).cantidad());
        assertEquals(80_000L, res.items().get(0).subtotal());
        assertEquals(80_000L, res.total());
        assertNotNull(res.items().get(0).id());
    }

    @Test
    void laCantidadDeUnServicioPorDefectoEsUno() {
        factura(EstadoFactura.ABIERTA);

        FacturaResponse res = service.agregarServicio(mecanico, "f1",
                new ItemServicioRequest("Alineación", null, 50_000L));

        assertEquals(1, res.items().get(0).cantidad());
        assertEquals(50_000L, res.total());
    }

    @Test
    void elTotalSumaTodosLosItemsYSeRecalculaAlQuitar() {
        factura(EstadoFactura.ABIERTA);

        service.agregarServicio(mecanico, "f1", new ItemServicioRequest("Cambio de aceite", 1, 80_000L));
        service.agregarRepuesto(mecanico, "f1", repuesto(2, 15_000L, 9_000L));
        FacturaResponse conTres = service.agregarAdicional(mecanico, "f1",
                new ItemAdicionalRequest("Domicilio", null, 10_000L));

        assertEquals(80_000L + 30_000L + 10_000L, conTres.total());

        String idRepuesto = conTres.items().get(1).id();
        FacturaResponse sinRepuesto = service.quitarItem(mecanico, "f1", idRepuesto);

        assertEquals(2, sinRepuesto.items().size());
        assertEquals(90_000L, sinRepuesto.total());
    }

    @Test
    void quitarUnItemInexistenteResponde404() {
        factura(EstadoFactura.ABIERTA);

        ApiException ex = error(() -> service.quitarItem(mecanico, "f1", "no-existe"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void soloElDuenoVeElCostoDelRepuesto() {
        factura(EstadoFactura.ABIERTA);

        FacturaResponse paraMecanico = service.agregarRepuesto(mecanico, "f1", repuesto(1, 15_000L, 9_000L));
        assertNull(paraMecanico.items().get(0).costoTaller());

        FacturaResponse paraDueno = service.obtener(dueno, "f1");
        assertEquals(9_000L, paraDueno.items().get(0).costoTaller());
    }

    // ---------------------------------------------------------------- cliente

    @Test
    void losDatosDelClienteExigenAutorizacion() {
        factura(EstadoFactura.ABIERTA);

        ApiException ex = error(() -> service.guardarCliente(mecanico, "f1",
                new ClienteRequest("Ana Ruiz", null, null, null, null, null)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void guardaElClienteConAutorizacionYLoQuitaSiVieneVacio() {
        factura(EstadoFactura.ABIERTA);

        FacturaResponse conCliente = service.guardarCliente(mecanico, "f1",
                new ClienteRequest(" Ana Ruiz ", "123", " ", null, null, true));
        assertEquals("Ana Ruiz", conCliente.cliente().nombre());
        assertTrue(conCliente.cliente().autorizoTratamientoDatos());

        FacturaResponse sinCliente = service.guardarCliente(mecanico, "f1",
                new ClienteRequest(" ", "", null, null, null, null));
        assertNull(sinCliente.cliente());
    }

    // ---------------------------------------------------------------- generar

    @Test
    void noGeneraUnaFacturaSinItems() {
        factura(EstadoFactura.ABIERTA);

        ApiException ex = error(() -> service.generar(mecanico, "f1"));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(consecutivoService, never()).siguienteFactura("t1");
    }

    @Test
    void generarAsignaElConsecutivoYDejaLaFacturaGenerada() {
        Factura f = factura(EstadoFactura.ABIERTA);
        f.setKilometraje(90_000);
        when(consecutivoService.siguienteFactura("t1")).thenReturn(7L);
        service.agregarRepuesto(mecanico, "f1", repuesto(1, 15_000L, null));

        FacturaResponse res = service.generar(mecanico, "f1");

        assertEquals(EstadoFactura.GENERADA, res.estado());
        assertEquals(7L, res.numero());
        assertEquals("carlos", res.generadaPor());
        assertNotNull(res.generadaEn());
        assertEquals(90_000, res.kilometraje());
    }

    @Test
    void unaFacturaGeneradaNoSeModifica() {
        factura(EstadoFactura.GENERADA);

        ApiException agregar = error(() -> service.agregarRepuesto(mecanico, "f1", repuesto(1, 1_000L, null)));
        ApiException cliente = error(() -> service.guardarCliente(mecanico, "f1",
                new ClienteRequest(null, null, null, null, null, null)));
        ApiException generar = error(() -> service.generar(mecanico, "f1"));

        assertEquals(HttpStatus.CONFLICT, agregar.getStatus());
        assertEquals(HttpStatus.CONFLICT, cliente.getStatus());
        assertEquals(HttpStatus.CONFLICT, generar.getStatus());
    }

    // ---------------------------------------------------------------- anular y descartar

    @Test
    void anulaUnaFacturaGeneradaConMotivo() {
        factura(EstadoFactura.GENERADA);

        FacturaResponse res = service.anular(dueno, "f1", "  Error en el precio del repuesto ");

        assertEquals(EstadoFactura.ANULADA, res.estado());
        assertEquals("Error en el precio del repuesto", res.motivoAnulacion());
        assertEquals("juan", res.anuladaPor());
        assertNotNull(res.anuladaEn());
    }

    @Test
    void soloSeAnulaUnaFacturaGeneradaQueNoEsteAnulada() {
        factura(EstadoFactura.ABIERTA);
        ApiException abierta = error(() -> service.anular(dueno, "f1", "Motivo válido"));
        assertEquals(HttpStatus.CONFLICT, abierta.getStatus());

        factura(EstadoFactura.ANULADA);
        ApiException anulada = error(() -> service.anular(dueno, "f1", "Motivo válido"));
        assertEquals(HttpStatus.CONFLICT, anulada.getStatus());
    }

    @Test
    void quienAbrioLaFacturaPuedeDescartarla() {
        Factura f = factura(EstadoFactura.ABIERTA);

        service.descartar(mecanico, "f1");

        verify(facturaRepository).delete(f);
    }

    @Test
    void otroMecanicoNoPuedeDescartarlaPeroElDuenoSi() {
        Factura f = factura(EstadoFactura.ABIERTA);

        ApiException ex = error(() -> service.descartar(otroMecanico, "f1"));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(facturaRepository, never()).delete(f);

        service.descartar(dueno, "f1");
        verify(facturaRepository).delete(f);
    }

    @Test
    void noSeDescartaUnaFacturaGenerada() {
        factura(EstadoFactura.GENERADA);

        ApiException ex = error(() -> service.descartar(dueno, "f1"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    // ---------------------------------------------------------------- concurrencia y aislamiento

    @Test
    void unConflictoDeEdicionSimultaneaResponde409() {
        factura(EstadoFactura.ABIERTA);
        when(facturaRepository.save(any(Factura.class))).thenThrow(new OptimisticLockingFailureException("choque"));

        ApiException ex = error(() -> service.agregarRepuesto(mecanico, "f1", repuesto(1, 1_000L, null)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void unaFacturaDeOtroTallerNoExiste() {
        ApiException ex = error(() -> service.obtener(dueno, "ajena"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    // ---------------------------------------------------------------- pago

    @Test
    void marcaUnaFacturaGeneradaComoPagada() {
        factura(EstadoFactura.GENERADA);

        FacturaResponse res = service.registrarPago(mecanico, "f1", true);

        assertTrue(res.pagada());
        assertNotNull(res.pagadaEn());
    }

    @Test
    void soloSeRegistraElPagoDeFacturasGeneradas() {
        factura(EstadoFactura.ABIERTA);
        assertEquals(HttpStatus.CONFLICT, error(() -> service.registrarPago(mecanico, "f1", true)).getStatus());

        factura(EstadoFactura.ANULADA);
        assertEquals(HttpStatus.CONFLICT, error(() -> service.registrarPago(mecanico, "f1", true)).getStatus());
    }

    @Test
    void soloElDuenoPuedeDevolverUnaFacturaAPendiente() {
        Factura f = factura(EstadoFactura.GENERADA);
        f.setPagadaEn(Instant.now());

        ApiException ex = error(() -> service.registrarPago(mecanico, "f1", false));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());

        FacturaResponse res = service.registrarPago(dueno, "f1", false);
        assertEquals(false, res.pagada());
    }
}
