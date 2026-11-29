package com.clscode.atelier.dto;

import jakarta.validation.constraints.NotNull;

public record PagoRequest(@NotNull(message = "Indica si la factura está pagada (true) o pendiente (false)") Boolean pagada) {
}
