package com.clscode.atelier.model;

/** Datos del vehículo escritos al abrir la factura. Viven dentro de la factura: ya no existe un registro aparte de vehículos. */
public class VehiculoFactura {

    private String placa;
    private String marca;
    private String modelo;
    private Integer anio;
    private TipoVehiculo tipo;

    public String getPlaca() { return placa; }
    public void setPlaca(String placa) { this.placa = placa; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }
    public Integer getAnio() { return anio; }
    public void setAnio(Integer anio) { this.anio = anio; }
    public TipoVehiculo getTipo() { return tipo; }
    public void setTipo(TipoVehiculo tipo) { this.tipo = tipo; }
}
