package com.clscode.atelier.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** Servicio del catálogo de un taller (RF-02). El precio es un entero en pesos colombianos. */
@Document(collection = "servicios")
@CompoundIndex(name = "taller_nombre_unico", def = "{'tallerId': 1, 'nombreClave': 1}", unique = true)
public class Servicio {

    @Id
    private String id;
    private String tallerId;
    private String nombre;
    /** Nombre en minúsculas y sin espacios repetidos: evita duplicados como "Alineación" y "alineación". */
    private String nombreClave;
    private long precio;
    /** Un servicio no se borra: se desactiva, para no romper facturas antiguas. */
    private boolean activo = true;
    private Instant creadoEn;
    private Instant actualizadoEn;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTallerId() { return tallerId; }
    public void setTallerId(String tallerId) { this.tallerId = tallerId; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getNombreClave() { return nombreClave; }
    public void setNombreClave(String nombreClave) { this.nombreClave = nombreClave; }
    public long getPrecio() { return precio; }
    public void setPrecio(long precio) { this.precio = precio; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public Instant getCreadoEn() { return creadoEn; }
    public void setCreadoEn(Instant creadoEn) { this.creadoEn = creadoEn; }
    public Instant getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(Instant actualizadoEn) { this.actualizadoEn = actualizadoEn; }
}
