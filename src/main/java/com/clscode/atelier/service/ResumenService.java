package com.clscode.atelier.service;

import com.clscode.atelier.dto.PeriodoResumen;
import com.clscode.atelier.dto.ResumenResponse;
import com.clscode.atelier.dto.ResumenResponse.DiaResumen;
import com.clscode.atelier.dto.ResumenResponse.ServicioMasPedido;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.EstadoFactura;
import com.clscode.atelier.model.Factura;
import com.clscode.atelier.model.ItemFactura;
import com.clscode.atelier.repository.FacturaBusquedaRepository;
import com.clscode.atelier.security.AuthUser;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Resumen semanal o mensual para el dueño (RF-10 / CU-10).
 * Se calcula en memoria: un taller genera unas pocas facturas al día, así que un mes son cientos de documentos.
 */
@Service
public class ResumenService {

    static final int MAX_DIAS = 366;
    static final int MAX_FACTURAS = 20_000;
    private static final int TOP_SERVICIOS = 5;

    private final FacturaBusquedaRepository busquedaRepository;

    public ResumenService(FacturaBusquedaRepository busquedaRepository) {
        this.busquedaRepository = busquedaRepository;
    }

    /**
     * Dos formas de pedirlo: (periodo + fecha opcional) o (desde + hasta). Sin nada, devuelve el mes actual.
     * La semana va de lunes a domingo y el mes es el mes calendario que contiene a "fecha".
     */
    public ResumenResponse resumir(AuthUser actor, PeriodoResumen periodo, LocalDate fecha,
                                   LocalDate desde, LocalDate hasta) {
        LocalDate inicio;
        LocalDate fin;
        if (desde != null || hasta != null) {
            if (periodo != null || fecha != null) {
                throw ApiException.peticionInvalida(
                        "Usa 'periodo' (con 'fecha' opcional) o 'desde' y 'hasta', no ambos a la vez.");
            }
            if (desde == null || hasta == null) {
                throw ApiException.peticionInvalida("Indica 'desde' y 'hasta' juntos.");
            }
            if (desde.isAfter(hasta)) {
                throw ApiException.peticionInvalida("La fecha 'desde' no puede ser posterior a 'hasta'.");
            }
            if (ChronoUnit.DAYS.between(desde, hasta) + 1 > MAX_DIAS) {
                throw ApiException.peticionInvalida("El rango no puede superar " + MAX_DIAS + " días.");
            }
            inicio = desde;
            fin = hasta;
        } else {
            PeriodoResumen tipo = periodo == null ? PeriodoResumen.MES : periodo;
            LocalDate base = fecha == null ? Fechas.hoy() : fecha;
            if (tipo == PeriodoResumen.SEMANA) {
                inicio = base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                fin = inicio.plusDays(6);
            } else {
                inicio = base.withDayOfMonth(1);
                fin = base.with(TemporalAdjusters.lastDayOfMonth());
            }
        }

        List<Factura> facturas = busquedaRepository.generadasEntre(actor.tallerId(),
                Fechas.inicioDelDia(inicio), Fechas.inicioDelDia(fin.plusDays(1)), MAX_FACTURAS + 1);
        if (facturas.size() > MAX_FACTURAS) {
            throw ApiException.peticionInvalida("El período tiene demasiadas facturas. Reduce el rango de fechas.");
        }
        return calcular(inicio, fin, facturas);
    }

    private static final class Acumulado {
        private final String descripcion;
        private int cantidad;
        private long ingresos;

        private Acumulado(String descripcion) {
            this.descripcion = descripcion;
        }
    }

    private ResumenResponse calcular(LocalDate inicio, LocalDate fin, List<Factura> facturas) {
        int generadas = 0;
        long totalFacturado = 0;
        int anuladas = 0;
        long totalAnulado = 0;
        int pendientesPago = 0;
        long porCobrar = 0;
        int cantidadServicios = 0;
        long ingresosServicios = 0;
        long ingresosRepuestos = 0;
        long ingresosAdicionales = 0;
        long utilidadRepuestos = 0;
        int repuestosSinCosto = 0;

        Map<String, Acumulado> servicios = new LinkedHashMap<>();
        Map<LocalDate, long[]> dias = new LinkedHashMap<>();
        for (LocalDate d = inicio; !d.isAfter(fin); d = d.plusDays(1)) {
            dias.put(d, new long[]{0, 0});
        }

        for (Factura factura : facturas) {
            if (factura.getEstado() == EstadoFactura.ANULADA) {
                anuladas++;
                totalAnulado += factura.getTotal();
                continue;
            }
            if (factura.getEstado() != EstadoFactura.GENERADA) {
                continue;
            }
            generadas++;
            totalFacturado += factura.getTotal();
            if (factura.getPagadaEn() == null) {
                pendientesPago++;
                porCobrar += factura.getTotal();
            }

            long[] dia = dias.get(factura.getGeneradaEn().atZone(Fechas.ZONA).toLocalDate());
            if (dia != null) {
                dia[0]++;
                dia[1] += factura.getTotal();
            }

            for (ItemFactura item : factura.getItems()) {
                switch (item.getTipo()) {
                    case SERVICIO -> {
                        cantidadServicios += item.getCantidad();
                        ingresosServicios += item.getSubtotal();
                        Acumulado acumulado = servicios.computeIfAbsent(
                                Texto.claveNombre(item.getDescripcion()), k -> new Acumulado(item.getDescripcion()));
                        acumulado.cantidad += item.getCantidad();
                        acumulado.ingresos += item.getSubtotal();
                    }
                    case REPUESTO -> {
                        ingresosRepuestos += item.getSubtotal();
                        if (item.getCostoTaller() == null) {
                            repuestosSinCosto++;
                        } else {
                            utilidadRepuestos += (item.getPrecioUnitario() - item.getCostoTaller()) * item.getCantidad();
                        }
                    }
                    case ADICIONAL -> ingresosAdicionales += item.getSubtotal();
                }
            }
        }

        List<ServicioMasPedido> masPedidos = servicios.values().stream()
                .sorted(Comparator.<Acumulado>comparingInt(a -> -a.cantidad)
                        .thenComparingLong(a -> -a.ingresos)
                        .thenComparing(a -> a.descripcion))
                .limit(TOP_SERVICIOS)
                .map(a -> new ServicioMasPedido(a.descripcion, a.cantidad, a.ingresos))
                .toList();

        List<DiaResumen> porDia = new ArrayList<>();
        dias.forEach((fecha, valores) -> porDia.add(new DiaResumen(fecha, (int) valores[0], valores[1])));

        long promedio = generadas == 0 ? 0 : totalFacturado / generadas;
        return new ResumenResponse(inicio, fin, Fechas.ZONA.getId(), generadas, totalFacturado, promedio,
                anuladas, totalAnulado, porCobrar, pendientesPago, cantidadServicios, ingresosServicios, ingresosRepuestos,
                ingresosAdicionales, utilidadRepuestos, repuestosSinCosto, masPedidos, porDia);
    }
}
