package com.clscode.atelier.dto;

import com.clscode.atelier.model.Rol;
import com.clscode.atelier.model.Usuario;

import java.time.Instant;

public record UsuarioResponse(
        String id,
        String tallerId,
        String usuario,
        String nombreCompleto,
        Rol rol,
        boolean activo,
        Instant creadoEn) {

    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getTallerId(), u.getUsuario(), u.getNombreCompleto(),
                u.getRol(), u.isActivo(), u.getCreadoEn());
    }
}
