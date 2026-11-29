package com.clscode.atelier.dto;

import com.clscode.atelier.model.Servicio;

import java.time.Instant;

public record ServicioResponse(
        String id,
        String nombre,
        long precio,
        boolean activo,
        Instant creadoEn,
        Instant actualizadoEn) {

    public static ServicioResponse de(Servicio s) {
        return new ServicioResponse(s.getId(), s.getNombre(), s.getPrecio(), s.isActivo(),
                s.getCreadoEn(), s.getActualizadoEn());
    }
}
