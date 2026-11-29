package com.clscode.atelier.dto;

import java.time.Instant;

public record AuthResponse(String token, String tipo, Instant expiraEn, UsuarioResponse usuario) {
}
