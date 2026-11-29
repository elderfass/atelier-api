package com.clscode.atelier.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ItemRepuestoRequest(
        @NotBlank(message = "El nombre del repuesto es obligatorio")
        @Size(max = 100, message = "El nombre admite máximo 100 caracteres")
        String nombre,

        @Size(max = 60, message = "La marca o referencia admite máximo 60 caracteres")
        String referencia,

        @Min(value = 1, message = "La cantidad mínima es 1")
        @Max(value = 9999, message = "La cantidad máxima es 9999")
        Integer cantidad,

        @NotNull(message = "El precio al cliente es obligatorio")
        @Positive(message = "El precio debe ser mayor que cero")
        @Max(value = 100_000_000L, message = "El precio no puede superar 100.000.000")
        Long precioUnitario,

        @Min(value = 0, message = "El costo no puede ser negativo")
        @Max(value = 100_000_000L, message = "El costo no puede superar 100.000.000")
        Long costoTaller) {
}
