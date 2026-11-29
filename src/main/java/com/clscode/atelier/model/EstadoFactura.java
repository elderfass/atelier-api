package com.clscode.atelier.model;

public enum EstadoFactura {
    /** Borrador editable: aún no tiene número. */
    ABIERTA,
    /** Cerrada con número consecutivo; ya no se modifica. */
    GENERADA,
    /** Dejó de valer (con motivo); se conserva para el historial. */
    ANULADA
}
