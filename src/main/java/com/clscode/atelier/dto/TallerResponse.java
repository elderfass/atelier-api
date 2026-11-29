package com.clscode.atelier.dto;

import com.clscode.atelier.model.Taller;

import java.time.Instant;

public record TallerResponse(
        String id,
        String nombre,
        String nit,
        String direccion,
        String telefono,
        Instant creadoEn,
        Instant actualizadoEn) {

    public static TallerResponse de(Taller t) {
        return new TallerResponse(t.getId(), t.getNombre(), t.getNit(), t.getDireccion(), t.getTelefono(),
                t.getCreadoEn(), t.getActualizadoEn());
    }
}
