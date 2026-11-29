package com.clscode.atelier.model;

/** Línea de una factura. Servicios, repuestos y adicionales se escriben directamente en la factura. */
public class ItemFactura {

    private String id;
    private TipoItem tipo;
    private String descripcion;
    private String referencia;
    private int cantidad;
    private long precioUnitario;
    private long subtotal;
    /** Costo del repuesto para el taller. Solo lo ve el dueño. */
    private Long costoTaller;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public TipoItem getTipo() { return tipo; }
    public void setTipo(TipoItem tipo) { this.tipo = tipo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = referencia; }
    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public long getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(long precioUnitario) { this.precioUnitario = precioUnitario; }
    public long getSubtotal() { return subtotal; }
    public void setSubtotal(long subtotal) { this.subtotal = subtotal; }
    public Long getCostoTaller() { return costoTaller; }
    public void setCostoTaller(Long costoTaller) { this.costoTaller = costoTaller; }
}
