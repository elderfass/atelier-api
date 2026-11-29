package com.clscode.atelier.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Comprobante de un servicio prestado (RF-05). Documento interno: NO es factura electrónica DIAN.
 * Los ítems van embebidos, así que cada cambio se guarda de forma atómica junto con el total.
 * El número consecutivo se asigna al generarla, no al abrirla.
 */
@Document(collection = "facturas")
@CompoundIndexes({
        @CompoundIndex(name = "taller_numero", def = "{'tallerId': 1, 'numero': 1}"),
        @CompoundIndex(name = "taller_creado", def = "{'tallerId': 1, 'creadoEn': -1}"),
        @CompoundIndex(name = "taller_placa", def = "{'tallerId': 1, 'vehiculo.placa': 1}"),
        @CompoundIndex(name = "taller_generada", def = "{'tallerId': 1, 'generadaEn': -1}")
})
public class Factura {

    @Id
    private String id;

    /** Control de concurrencia: si dos personas editan a la vez, la segunda recibe un conflicto en vez de pisar la primera. */
    @Version
    private Long version;

    private String tallerId;
    private Long numero;
    private EstadoFactura estado;
    private VehiculoFactura vehiculo;
    /** Kilometraje del vehículo en esta visita. */
    private Integer kilometraje;
    private ClienteFactura cliente;
    private List<ItemFactura> items = new ArrayList<>();
    /** Siempre calculado en el servidor, en pesos enteros. */
    private long total;

    private String creadaPorId;
    private String creadaPor;
    private String generadaPor;
    private String anuladaPor;
    private String motivoAnulacion;
    private Instant creadoEn;
    private Instant actualizadoEn;
    private Instant generadaEn;
    private Instant anuladaEn;
    /** null = pendiente de pago. Solo aplica a facturas generadas. */
    private Instant pagadaEn;
    private String pagadaPor;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    public String getTallerId() { return tallerId; }
    public void setTallerId(String tallerId) { this.tallerId = tallerId; }
    public Long getNumero() { return numero; }
    public void setNumero(Long numero) { this.numero = numero; }
    public EstadoFactura getEstado() { return estado; }
    public void setEstado(EstadoFactura estado) { this.estado = estado; }
    public VehiculoFactura getVehiculo() { return vehiculo; }
    public void setVehiculo(VehiculoFactura vehiculo) { this.vehiculo = vehiculo; }
    public Integer getKilometraje() { return kilometraje; }
    public void setKilometraje(Integer kilometraje) { this.kilometraje = kilometraje; }
    public ClienteFactura getCliente() { return cliente; }
    public void setCliente(ClienteFactura cliente) { this.cliente = cliente; }
    public List<ItemFactura> getItems() { return items; }
    public void setItems(List<ItemFactura> items) { this.items = items; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public String getCreadaPorId() { return creadaPorId; }
    public void setCreadaPorId(String creadaPorId) { this.creadaPorId = creadaPorId; }
    public String getCreadaPor() { return creadaPor; }
    public void setCreadaPor(String creadaPor) { this.creadaPor = creadaPor; }
    public String getGeneradaPor() { return generadaPor; }
    public void setGeneradaPor(String generadaPor) { this.generadaPor = generadaPor; }
    public String getAnuladaPor() { return anuladaPor; }
    public void setAnuladaPor(String anuladaPor) { this.anuladaPor = anuladaPor; }
    public String getMotivoAnulacion() { return motivoAnulacion; }
    public void setMotivoAnulacion(String motivoAnulacion) { this.motivoAnulacion = motivoAnulacion; }
    public Instant getCreadoEn() { return creadoEn; }
    public void setCreadoEn(Instant creadoEn) { this.creadoEn = creadoEn; }
    public Instant getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(Instant actualizadoEn) { this.actualizadoEn = actualizadoEn; }
    public Instant getGeneradaEn() { return generadaEn; }
    public void setGeneradaEn(Instant generadaEn) { this.generadaEn = generadaEn; }
    public Instant getAnuladaEn() { return anuladaEn; }
    public void setAnuladaEn(Instant anuladaEn) { this.anuladaEn = anuladaEn; }
    public Instant getPagadaEn() { return pagadaEn; }
    public void setPagadaEn(Instant pagadaEn) { this.pagadaEn = pagadaEn; }
    public String getPagadaPor() { return pagadaPor; }
    public void setPagadaPor(String pagadaPor) { this.pagadaPor = pagadaPor; }
}
