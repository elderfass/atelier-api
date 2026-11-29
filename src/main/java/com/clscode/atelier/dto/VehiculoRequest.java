package com.clscode.atelier.dto;

import com.clscode.atelier.model.TipoVehiculo;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Obligatorios: placa, marca y tipo. El resto es opcional para no frenar la atención en el taller. */
public record VehiculoRequest(
        @NotBlank(message = "La placa es obligatoria")
        @Size(max = 12, message = "La placa es demasiado larga")
        String placa,

        @NotBlank(message = "La marca es obligatoria")
        @Size(max = 50, message = "La marca admite máximo 50 caracteres")
        String marca,

        @Size(max = 60, message = "El modelo admite máximo 60 caracteres")
        String modelo,

        @Min(value = 1900, message = "El año no puede ser menor a 1900")
        @Max(value = 2100, message = "El año no es válido")
        Integer anio,

        @Size(max = 30, message = "El color admite máximo 30 caracteres")
        String color,

        @Min(value = 0, message = "El kilometraje no puede ser negativo")
        @Max(value = 9_999_999, message = "El kilometraje no es válido")
        Integer kilometraje,

        @NotNull(message = "El tipo de vehículo es obligatorio")
        TipoVehiculo tipo) {
}
