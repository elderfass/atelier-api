package com.clscode.atelier.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Un servicio se escribe en la factura con su descripción y su precio. No hay catálogo. */
public record ItemServicioRequest(
        @NotBlank(message = "La descripción del servicio es obligatoria")
        @Size(max = 100, message = "La descripción admite máximo 100 caracteres")
        String descripcion,

        @Min(value = 1, message = "La cantidad mínima es 1")
        @Max(value = 9999, message = "La cantidad máxima es 9999")
        Integer cantidad,

        @NotNull(message = "El precio es obligatorio")
        @Positive(message = "El precio debe ser mayor que cero")
        @Max(value = 100_000_000L, message = "El precio no puede superar 100.000.000")
        Long precioUnitario) {
}
