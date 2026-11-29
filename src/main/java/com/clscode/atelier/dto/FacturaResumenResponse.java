package com.clscode.atelier.dto;

import com.clscode.atelier.model.EstadoFactura;
import com.clscode.atelier.model.Factura;
import com.clscode.atelier.model.ItemFactura;
import com.clscode.atelier.model.TipoItem;

import java.time.Instant;
import java.util.stream.Collectors;

/** Versión corta para listados: sin ítems ni costos. */
public record FacturaResumenResponse(
        String id,
        Long numero,
        EstadoFactura estado,
        String placa,
        String marca,
        String modelo,
        String clienteNombre,
        /** Nombres de los servicios de la factura, separados por coma. */
        String servicios,
        long total,
        int cantidadItems,
        boolean pagada,
        String creadaPor,
        Instant creadoEn,
        Instant generadaEn) {

    public static FacturaResumenResponse de(Factura f) {
        String placa = f.getVehiculo() == null ? null : f.getVehiculo().getPlaca();
        String marca = f.getVehiculo() == null ? null : f.getVehiculo().getMarca();
        String modelo = f.getVehiculo() == null ? null : f.getVehiculo().getModelo();
        String cliente = f.getCliente() == null ? null : f.getCliente().getNombre();
        String servicios = f.getItems().stream()
                .filter(i -> i.getTipo() == TipoItem.SERVICIO)
                .map(ItemFactura::getDescripcion)
                .distinct()
                .collect(Collectors.joining(", "));
        return new FacturaResumenResponse(f.getId(), f.getNumero(), f.getEstado(), placa, marca, modelo, cliente,
                servicios.isEmpty() ? null : servicios, f.getTotal(), f.getItems().size(),
                f.getPagadaEn() != null, f.getCreadaPor(), f.getCreadoEn(), f.getGeneradaEn());
    }
}
