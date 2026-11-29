package com.clscode.atelier.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Resumen de un período (RF-10 / CU-10). Cuenta las facturas por su fecha de generación, en hora de Colombia.
 * Las anuladas no suman al total facturado: se informan aparte.
 */
public record ResumenResponse(
        LocalDate desde,
        LocalDate hasta,
        String zonaHoraria,
        int facturasGeneradas,
        long totalFacturado,
        long promedioPorFactura,
        int facturasAnuladas,
        long totalAnulado,
        /** Total de las facturas generadas del período que aún no se han marcado como pagadas. */
        long totalPorCobrar,
        int facturasPendientesPago,
        int cantidadServicios,
        long ingresosServicios,
        long ingresosRepuestos,
        long ingresosAdicionales,
        /** Suma de (precio - costo) x cantidad, solo en repuestos con costo registrado. */
        long utilidadRepuestos,
        /** Repuestos sin costo registrado: si es mayor que 0, la utilidad es parcial. */
        int repuestosSinCosto,
        List<ServicioMasPedido> serviciosMasPedidos,
        List<DiaResumen> porDia) {

    public record ServicioMasPedido(String descripcion, int cantidad, long ingresos) {
    }

    public record DiaResumen(LocalDate fecha, int facturas, long total) {
    }
}
