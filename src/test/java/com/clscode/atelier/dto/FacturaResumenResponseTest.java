package com.clscode.atelier.dto;

import com.clscode.atelier.model.ClienteFactura;
import com.clscode.atelier.model.EstadoFactura;
import com.clscode.atelier.model.Factura;
import com.clscode.atelier.model.ItemFactura;
import com.clscode.atelier.model.TipoItem;
import com.clscode.atelier.model.VehiculoFactura;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FacturaResumenResponseTest {

    private static ItemFactura item(TipoItem tipo, String descripcion) {
        ItemFactura i = new ItemFactura();
        i.setTipo(tipo);
        i.setDescripcion(descripcion);
        return i;
    }

    private static Factura base() {
        Factura f = new Factura();
        f.setId("f1");
        f.setEstado(EstadoFactura.GENERADA);
        f.setNumero(147L);
        f.setTotal(128_000L);
        VehiculoFactura v = new VehiculoFactura();
        v.setPlaca("KLM482");
        v.setMarca("Chevrolet");
        v.setModelo("Spark");
        f.setVehiculo(v);
        return f;
    }

    @Test
    void incluyeClienteServiciosYEstadoDePago() {
        Factura f = base();
        ClienteFactura c = new ClienteFactura();
        c.setNombre("Andrea Ruiz");
        f.setCliente(c);
        f.getItems().add(item(TipoItem.SERVICIO, "Cambio de aceite y filtro"));
        f.getItems().add(item(TipoItem.REPUESTO, "Filtro"));
        f.getItems().add(item(TipoItem.SERVICIO, "Alineación"));
        f.getItems().add(item(TipoItem.SERVICIO, "Alineación"));

        FacturaResumenResponse r = FacturaResumenResponse.de(f);

        assertEquals("Andrea Ruiz", r.clienteNombre());
        assertEquals("Cambio de aceite y filtro, Alineación", r.servicios());
        assertEquals(4, r.cantidadItems());
        assertFalse(r.pagada());

        f.setPagadaEn(Instant.now());
        assertTrue(FacturaResumenResponse.de(f).pagada());
    }

    @Test
    void sinClienteNiServiciosDevuelveNulos() {
        FacturaResumenResponse r = FacturaResumenResponse.de(base());

        assertNull(r.clienteNombre());
        assertNull(r.servicios());
    }
}
