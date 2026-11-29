package com.clscode.atelier.model;

import java.time.Instant;

/** Datos opcionales del cliente (RF-04). Solo se guardan si el cliente autorizó el tratamiento de sus datos. */
public class ClienteFactura {

    private String nombre;
    private String cedula;
    private String telefono;
    private String direccion;
    private String correo;
    private boolean autorizoDatos;
    private Instant autorizacionEn;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCedula() { return cedula; }
    public void setCedula(String cedula) { this.cedula = cedula; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public boolean isAutorizoDatos() { return autorizoDatos; }
    public void setAutorizoDatos(boolean autorizoDatos) { this.autorizoDatos = autorizoDatos; }
    public Instant getAutorizacionEn() { return autorizacionEn; }
    public void setAutorizacionEn(Instant autorizacionEn) { this.autorizacionEn = autorizacionEn; }
}
