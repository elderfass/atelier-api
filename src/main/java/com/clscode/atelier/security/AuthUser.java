package com.clscode.atelier.security;

import com.clscode.atelier.model.Rol;

/**
 * Usuario autenticado de la petición actual. El tallerId sale de aquí (del token validado),
 * NUNCA del cuerpo de la petición: así un taller no puede leer ni escribir datos de otro.
 */
public record AuthUser(String id, String tallerId, String usuario, Rol rol) {
}
