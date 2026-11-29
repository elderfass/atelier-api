package com.clscode.atelier.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Todos los datos son opcionales. Si se envía alguno, autorizaTratamientoDatos debe ser true.
 * Si se envían todos vacíos, se quita el cliente de la factura.
 */
public record ClienteRequest(
        @Size(max = 120, message = "El nombre admite máximo 120 caracteres")
        String nombre,

        @Size(max = 20, message = "La cédula admite máximo 20 caracteres")
        String cedula,

        @Size(max = 30, message = "El teléfono admite máximo 30 caracteres")
        String telefono,

        @Size(max = 160, message = "La dirección admite máximo 160 caracteres")
        String direccion,

        @Email(message = "El correo no es válido")
        @Size(max = 120, message = "El correo admite máximo 120 caracteres")
        String correo,

        Boolean autorizaTratamientoDatos) {
}
