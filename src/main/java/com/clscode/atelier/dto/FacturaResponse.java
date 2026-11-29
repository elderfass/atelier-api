package com.clscode.atelier.dto;

import com.clscode.atelier.model.ClienteFactura;
import com.clscode.atelier.model.EstadoFactura;
import com.clscode.atelier.model.Factura;
import com.clscode.atelier.model.ItemFactura;
import com.clscode.atelier.model.TipoItem;
import com.clscode.atelier.model.TipoVehiculo;
import com.clscode.atelier.model.VehiculoFactura;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

public record FacturaResponse(
        String id,
        Long numero,
        EstadoFactura estado,
        VehiculoResumen vehiculo,
        Integer kilometraje,
        ClienteResponse cliente,
        List<ItemResponse> items,
        long total,
        boolean pagada,
        Instant pagadaEn,
        String creadaPor,
        Instant creadoEn,
        Instant generadaEn,
        String generadaPor,
        Instant anuladaEn,
        String anuladaPor,
        String motivoAnulacion) {

    public record VehiculoResumen(String placa, String marca, String modelo, Integer anio, TipoVehiculo tipo) {
    }

    public record ClienteResponse(String nombre, String cedula, String telefono, String direccion, String correo,
                                  boolean autorizoTratamientoDatos) {
    }

    /** Los campos nulos se omiten: así el mecánico nunca ve ni siquiera la clave "costoTaller". */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ItemResponse(String id, TipoItem tipo, String descripcion, String referencia, int cantidad,
                               long precioUnitario, long subtotal, Long costoTaller) {
    }

    /** verCostos = true solo para el dueño. */
    public static FacturaResponse de(Factura f, boolean verCostos) {
        VehiculoFactura v = f.getVehiculo();
        VehiculoResumen vehiculo = v == null ? null
                : new VehiculoResumen(v.getPlaca(), v.getMarca(), v.getModelo(), v.getAnio(), v.getTipo());

        ClienteFactura c = f.getCliente();
        ClienteResponse cliente = c == null ? null
                : new ClienteResponse(c.getNombre(), c.getCedula(), c.getTelefono(), c.getDireccion(),
                        c.getCorreo(), c.isAutorizoDatos());

        List<ItemResponse> items = f.getItems().stream()
                .map(i -> itemDe(i, verCostos))
                .toList();

        return new FacturaResponse(f.getId(), f.getNumero(), f.getEstado(), vehiculo, f.getKilometraje(), cliente,
                items, f.getTotal(), f.getPagadaEn() != null, f.getPagadaEn(), f.getCreadaPor(), f.getCreadoEn(), f.getGeneradaEn(), f.getGeneradaPor(),
                f.getAnuladaEn(), f.getAnuladaPor(), f.getMotivoAnulacion());
    }

    private static ItemResponse itemDe(ItemFactura i, boolean verCostos) {
        return new ItemResponse(i.getId(), i.getTipo(), i.getDescripcion(), i.getReferencia(), i.getCantidad(),
                i.getPrecioUnitario(), i.getSubtotal(), verCostos ? i.getCostoTaller() : null);
    }
}
