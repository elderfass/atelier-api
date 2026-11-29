package com.clscode.atelier.service;

import com.clscode.atelier.dto.ClienteRequest;
import com.clscode.atelier.dto.CrearFacturaRequest;
import com.clscode.atelier.dto.FacturaResponse;
import com.clscode.atelier.dto.FacturaResumenResponse;
import com.clscode.atelier.dto.ItemAdicionalRequest;
import com.clscode.atelier.dto.ItemRepuestoRequest;
import com.clscode.atelier.dto.ItemServicioRequest;
import com.clscode.atelier.dto.PaginaResponse;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.ClienteFactura;
import com.clscode.atelier.model.EstadoFactura;
import com.clscode.atelier.model.Factura;
import com.clscode.atelier.model.ItemFactura;
import com.clscode.atelier.model.Rol;
import com.clscode.atelier.model.TipoItem;
import com.clscode.atelier.model.VehiculoFactura;
import com.clscode.atelier.repository.FacturaBusquedaRepository;
import com.clscode.atelier.repository.FacturaRepository;
import com.clscode.atelier.security.AuthUser;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Comprobantes (RF-05 a RF-09, RF-11 y RF-12 parcial). Reglas principales:
 * - ABIERTA se edita; GENERADA y ANULADA no se tocan.
 * - El total se recalcula siempre aquí, nunca viene del cliente.
 * - Vehículo y servicios se escriben en la propia factura: no hay registro aparte de vehículos ni catálogo.
 * - El número consecutivo se asigna al generar.
 */
@Service
public class FacturaService {

    /** Formato flexible a propósito: acepta placas de carro, moto, remolque y antiguas (5 a 7 letras/números). */
    private static final Pattern PLACA = Pattern.compile("^[A-Z0-9]{5,7}$");
    private static final String MSG_PLACA_INVALIDA =
            "La placa debe tener entre 5 y 7 letras o números (por ejemplo ABC123).";
    private static final int MAX_ITEMS = 100;
    private static final int TAMANO_MAXIMO = 100;
    private static final String MSG_NO_ENCONTRADA = "Factura no encontrada.";
    private static final String MSG_NO_EDITABLE =
            "La factura ya fue generada y no se puede modificar. Si hay un error, el dueño debe anularla y se crea una nueva.";
    private static final String MSG_CONCURRENCIA =
            "Otra persona modificó esta factura al mismo tiempo. Recárgala e intenta de nuevo.";

    private final FacturaRepository facturaRepository;
    private final FacturaBusquedaRepository busquedaRepository;
    private final ConsecutivoService consecutivoService;

    public FacturaService(FacturaRepository facturaRepository,
                          FacturaBusquedaRepository busquedaRepository,
                          ConsecutivoService consecutivoService) {
        this.facturaRepository = facturaRepository;
        this.busquedaRepository = busquedaRepository;
        this.consecutivoService = consecutivoService;
    }

    // ------------------------------------------------------------------ crear y consultar

    public FacturaResponse crear(AuthUser actor, CrearFacturaRequest req) {
        validarAnio(req.anio());
        VehiculoFactura vehiculo = new VehiculoFactura();
        vehiculo.setPlaca(placaValida(req.placa()));
        vehiculo.setMarca(Texto.normalizarEspacios(req.marca()));
        vehiculo.setModelo(Texto.limpiar(req.modelo()));
        vehiculo.setAnio(req.anio());
        vehiculo.setTipo(req.tipo());

        Instant ahora = Instant.now();
        Factura factura = new Factura();
        factura.setTallerId(actor.tallerId());
        factura.setEstado(EstadoFactura.ABIERTA);
        factura.setVehiculo(vehiculo);
        factura.setKilometraje(req.kilometraje());
        factura.setTotal(0L);
        factura.setCreadaPorId(actor.id());
        factura.setCreadaPor(actor.usuario());
        factura.setCreadoEn(ahora);
        factura.setActualizadoEn(ahora);
        return responder(guardar(factura), actor);
    }

    public FacturaResponse obtener(AuthUser actor, String id) {
        return responder(buscar(actor, id), actor);
    }

    public FacturaResponse obtenerPorNumero(AuthUser actor, long numero) {
        Factura factura = facturaRepository.findByTallerIdAndNumero(actor.tallerId(), numero)
                .orElseThrow(() -> ApiException.noEncontrado(MSG_NO_ENCONTRADA));
        return responder(factura, actor);
    }

    /**
     * Historial paginado, más recientes primero. Filtros opcionales: estado, prefijo de placa y
     * fecha de creación (desde y hasta inclusivos, en hora de Colombia).
     */
    public PaginaResponse<FacturaResumenResponse> listar(AuthUser actor, EstadoFactura estado, String placa,
                                                         LocalDate desde, LocalDate hasta,
                                                         int pagina, int tamano) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw ApiException.peticionInvalida("La fecha 'desde' no puede ser posterior a 'hasta'.");
        }
        String prefijo = placa == null ? null : Texto.normalizarPlaca(placa).replaceAll("[^A-Z0-9]", "");
        Instant desdeInstante = desde == null ? null : Fechas.inicioDelDia(desde);
        Instant hastaExclusivo = hasta == null ? null : Fechas.inicioDelDia(hasta.plusDays(1));
        Pageable pageable = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamano, 1), TAMANO_MAXIMO));

        Page<Factura> resultado = busquedaRepository.buscar(actor.tallerId(), estado, prefijo,
                desdeInstante, hastaExclusivo, pageable);
        return PaginaResponse.de(resultado.map(FacturaResumenResponse::de));
    }

    // ------------------------------------------------------------------ cliente

    public FacturaResponse guardarCliente(AuthUser actor, String id, ClienteRequest req) {
        Factura factura = abierta(actor, id);

        String nombre = Texto.limpiar(req.nombre());
        String cedula = Texto.limpiar(req.cedula());
        String telefono = Texto.limpiar(req.telefono());
        String direccion = Texto.limpiar(req.direccion());
        String correo = Texto.limpiar(req.correo());

        boolean hayDatos = nombre != null || cedula != null || telefono != null || direccion != null || correo != null;
        if (!hayDatos) {
            factura.setCliente(null);
        } else {
            if (!Boolean.TRUE.equals(req.autorizaTratamientoDatos())) {
                throw ApiException.peticionInvalida(
                        "Para guardar datos del cliente, él debe autorizar el tratamiento de sus datos personales.");
            }
            ClienteFactura cliente = new ClienteFactura();
            cliente.setNombre(nombre);
            cliente.setCedula(cedula);
            cliente.setTelefono(telefono);
            cliente.setDireccion(direccion);
            cliente.setCorreo(correo);
            cliente.setAutorizoDatos(true);
            cliente.setAutorizacionEn(Instant.now());
            factura.setCliente(cliente);
        }
        factura.setActualizadoEn(Instant.now());
        return responder(guardar(factura), actor);
    }

    // ------------------------------------------------------------------ ítems

    public FacturaResponse agregarServicio(AuthUser actor, String id, ItemServicioRequest req) {
        Factura factura = abierta(actor, id);
        ItemFactura item = new ItemFactura();
        item.setTipo(TipoItem.SERVICIO);
        item.setDescripcion(Texto.normalizarEspacios(req.descripcion()));
        item.setCantidad(cantidadOUno(req.cantidad()));
        item.setPrecioUnitario(req.precioUnitario());
        return agregar(actor, factura, item);
    }

    public FacturaResponse agregarRepuesto(AuthUser actor, String id, ItemRepuestoRequest req) {
        Factura factura = abierta(actor, id);
        ItemFactura item = new ItemFactura();
        item.setTipo(TipoItem.REPUESTO);
        item.setDescripcion(Texto.normalizarEspacios(req.nombre()));
        item.setReferencia(Texto.limpiar(req.referencia()));
        item.setCantidad(cantidadOUno(req.cantidad()));
        item.setPrecioUnitario(req.precioUnitario());
        item.setCostoTaller(req.costoTaller());
        return agregar(actor, factura, item);
    }

    public FacturaResponse agregarAdicional(AuthUser actor, String id, ItemAdicionalRequest req) {
        Factura factura = abierta(actor, id);
        ItemFactura item = new ItemFactura();
        item.setTipo(TipoItem.ADICIONAL);
        item.setDescripcion(Texto.normalizarEspacios(req.descripcion()));
        item.setCantidad(cantidadOUno(req.cantidad()));
        item.setPrecioUnitario(req.precioUnitario());
        return agregar(actor, factura, item);
    }

    public FacturaResponse quitarItem(AuthUser actor, String id, String itemId) {
        Factura factura = abierta(actor, id);
        boolean quitado = factura.getItems().removeIf(i -> i.getId().equals(itemId));
        if (!quitado) {
            throw ApiException.noEncontrado("El ítem no existe en esta factura.");
        }
        recalcular(factura);
        factura.setActualizadoEn(Instant.now());
        return responder(guardar(factura), actor);
    }

    // ------------------------------------------------------------------ ciclo de vida

    /** Cierra la factura: asigna el número consecutivo y la deja sin edición. */
    public FacturaResponse generar(AuthUser actor, String id) {
        Factura factura = abierta(actor, id);
        if (factura.getItems().isEmpty()) {
            throw ApiException.peticionInvalida("Agrega al menos un servicio o repuesto antes de generar la factura.");
        }
        Instant ahora = Instant.now();
        factura.setNumero(consecutivoService.siguienteFactura(actor.tallerId()));
        factura.setEstado(EstadoFactura.GENERADA);
        factura.setGeneradaEn(ahora);
        factura.setGeneradaPor(actor.usuario());
        factura.setActualizadoEn(ahora);
        return responder(guardar(factura), actor);
    }

    /** RF-06: una factura generada no se edita; se anula con motivo y se crea otra. Lo exige el controller (solo dueño). */
    public FacturaResponse anular(AuthUser actor, String id, String motivo) {
        Factura factura = buscar(actor, id);
        if (factura.getEstado() == EstadoFactura.ANULADA) {
            throw ApiException.conflicto("La factura ya está anulada.");
        }
        if (factura.getEstado() != EstadoFactura.GENERADA) {
            throw ApiException.conflicto("Solo se anulan facturas generadas. Una factura abierta se descarta.");
        }
        Instant ahora = Instant.now();
        factura.setEstado(EstadoFactura.ANULADA);
        factura.setAnuladaEn(ahora);
        factura.setAnuladaPor(actor.usuario());
        factura.setMotivoAnulacion(motivo.trim());
        factura.setActualizadoEn(ahora);
        return responder(guardar(factura), actor);
    }

    /** Borra un borrador (no tiene número, así que no deja huecos). Lo puede hacer quien la abrió o el dueño. */
    public void descartar(AuthUser actor, String id) {
        Factura factura = buscar(actor, id);
        if (factura.getEstado() != EstadoFactura.ABIERTA) {
            throw ApiException.conflicto("Solo se pueden descartar facturas abiertas. Las generadas se anulan.");
        }
        boolean esQuienLaAbrio = actor.id().equals(factura.getCreadaPorId());
        if (!esQuienLaAbrio && actor.rol() != Rol.DUENO) {
            throw ApiException.prohibido("Solo quien abrió la factura o el dueño pueden descartarla.");
        }
        facturaRepository.delete(factura);
    }

    /**
     * Marca una factura generada como pagada o la devuelve a pendiente. Sin abonos: es pagada o pendiente.
     * Cualquiera del equipo registra el pago; solo el dueño puede devolverlo a pendiente.
     */
    public FacturaResponse registrarPago(AuthUser actor, String id, boolean pagada) {
        Factura factura = buscar(actor, id);
        if (factura.getEstado() != EstadoFactura.GENERADA) {
            throw ApiException.conflicto("Solo se registra el pago de facturas generadas.");
        }
        if (pagada) {
            if (factura.getPagadaEn() != null) {
                return responder(factura, actor);
            }
            factura.setPagadaEn(Instant.now());
            factura.setPagadaPor(actor.usuario());
        } else {
            if (actor.rol() != Rol.DUENO) {
                throw ApiException.prohibido("Solo el dueño puede devolver una factura a pendiente de pago.");
            }
            factura.setPagadaEn(null);
            factura.setPagadaPor(null);
        }
        factura.setActualizadoEn(Instant.now());
        return responder(guardar(factura), actor);
    }

    // ------------------------------------------------------------------ internos

    private Factura buscar(AuthUser actor, String id) {
        return facturaRepository.findByIdAndTallerId(id, actor.tallerId())
                .orElseThrow(() -> ApiException.noEncontrado(MSG_NO_ENCONTRADA));
    }

    private Factura abierta(AuthUser actor, String id) {
        Factura factura = buscar(actor, id);
        if (factura.getEstado() != EstadoFactura.ABIERTA) {
            throw ApiException.conflicto(MSG_NO_EDITABLE);
        }
        return factura;
    }

    private FacturaResponse agregar(AuthUser actor, Factura factura, ItemFactura item) {
        if (factura.getItems().size() >= MAX_ITEMS) {
            throw ApiException.peticionInvalida("Una factura admite máximo " + MAX_ITEMS + " ítems.");
        }
        item.setId(UUID.randomUUID().toString());
        item.setSubtotal(subtotal(item.getCantidad(), item.getPrecioUnitario()));
        factura.getItems().add(item);
        recalcular(factura);
        factura.setActualizadoEn(Instant.now());
        return responder(guardar(factura), actor);
    }

    private void recalcular(Factura factura) {
        try {
            long total = 0L;
            for (ItemFactura item : factura.getItems()) {
                total = Math.addExact(total, item.getSubtotal());
            }
            factura.setTotal(total);
        } catch (ArithmeticException e) {
            throw ApiException.peticionInvalida("El total de la factura supera el máximo permitido.");
        }
    }

    private static long subtotal(int cantidad, long precioUnitario) {
        try {
            return Math.multiplyExact((long) cantidad, precioUnitario);
        } catch (ArithmeticException e) {
            throw ApiException.peticionInvalida("El valor del ítem supera el máximo permitido.");
        }
    }

    private static String placaValida(String placaIngresada) {
        String placa = Texto.normalizarPlaca(placaIngresada);
        if (!PLACA.matcher(placa).matches()) {
            throw ApiException.peticionInvalida(MSG_PLACA_INVALIDA);
        }
        return placa;
    }

    private static void validarAnio(Integer anio) {
        int maximo = Year.now().getValue() + 1;
        if (anio != null && anio > maximo) {
            throw ApiException.peticionInvalida("El año no puede ser mayor a " + maximo + ".");
        }
    }

    private Factura guardar(Factura factura) {
        try {
            return facturaRepository.save(factura);
        } catch (OptimisticLockingFailureException e) {
            throw ApiException.conflicto(MSG_CONCURRENCIA);
        }
    }

    private static FacturaResponse responder(Factura factura, AuthUser actor) {
        return FacturaResponse.de(factura, actor.rol() == Rol.DUENO);
    }

    private static int cantidadOUno(Integer cantidad) {
        return cantidad == null ? 1 : cantidad;
    }
}
