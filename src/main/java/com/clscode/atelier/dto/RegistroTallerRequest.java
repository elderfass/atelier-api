package com.clscode.atelier.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegistroTallerRequest(
        @NotBlank(message = "El nombre del taller es obligatorio")
        @Size(max = 120, message = "El nombre del taller admite máximo 120 caracteres")
        String nombreTaller,

        @Size(max = 30, message = "El NIT admite máximo 30 caracteres")
        String nit,

        @Size(max = 160, message = "La dirección admite máximo 160 caracteres")
        String direccion,

        @Size(max = 30, message = "El teléfono admite máximo 30 caracteres")
        String telefono,

        @NotBlank(message = "Tu nombre completo es obligatorio")
        @Size(max = 120, message = "El nombre admite máximo 120 caracteres")
        String nombreCompleto,

        @NotBlank(message = "El usuario es obligatorio")
        @Pattern(regexp = "^[a-zA-Z0-9._@+-]{4,100}$",
                message = "El correo o usuario debe tener de 4 a 100 caracteres: letras, números y . _ @ + -")
        String usuario,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
        String contrasena) {
}
