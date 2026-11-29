package com.clscode.atelier.dto;

import jakarta.validation.constraints.NotNull;

public record ActivoRequest(@NotNull(message = "Indica si la cuenta queda activa (true) o desactivada (false)") Boolean activo) {
}
