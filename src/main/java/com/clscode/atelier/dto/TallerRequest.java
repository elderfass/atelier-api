package com.clscode.atelier.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TallerRequest(
        @NotBlank(message = "El nombre del taller es obligatorio")
        @Size(max = 120, message = "El nombre del taller admite máximo 120 caracteres")
        String nombre,

        @Size(max = 30, message = "El NIT admite máximo 30 caracteres")
        String nit,

        @Size(max = 160, message = "La dirección admite máximo 160 caracteres")
        String direccion,

        @Size(max = 30, message = "El teléfono admite máximo 30 caracteres")
        String telefono) {
}
