package com.clscode.atelier.security;

import com.clscode.atelier.model.Rol;
import com.clscode.atelier.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey key;
    private final long expirationMinutes;

    public JwtService(@Value("${atelier.jwt.secret:}") String secret,
                      @Value("${atelier.jwt.expiration-minutes:480}") long expirationMinutes) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT_SECRET no está configurado o tiene menos de 32 caracteres. "
                            + "Defínelo como variable de entorno o ejecuta con el perfil 'dev'.");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = expirationMinutes;
    }

    public record Token(String valor, Instant expiraEn) {
    }

    public Token generar(Usuario usuario) {
        Instant ahora = Instant.now();
        Instant expira = ahora.plus(expirationMinutes, ChronoUnit.MINUTES);
        String jwt = Jwts.builder()
                .subject(usuario.getId())
                .claim("tallerId", usuario.getTallerId())
                .claim("usuario", usuario.getUsuario())
                .claim("rol", usuario.getRol().name())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(expira))
                .signWith(key)
                .compact();
        return new Token(jwt, expira);
    }

    /** Valida firma y vigencia. Lanza JwtException (o IllegalArgumentException) si el token no sirve. */
    public AuthUser leer(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        return new AuthUser(
                claims.getSubject(),
                claims.get("tallerId", String.class),
                claims.get("usuario", String.class),
                Rol.valueOf(claims.get("rol", String.class)));
    }
}
