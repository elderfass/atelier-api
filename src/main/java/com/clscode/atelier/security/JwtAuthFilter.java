package com.clscode.atelier.security;

import com.clscode.atelier.model.Usuario;
import com.clscode.atelier.repository.UsuarioRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Lee el token "Authorization: Bearer ...". Además de validar la firma, consulta que el usuario
 * siga existiendo y activo: si el dueño desactiva a un mecánico, su token deja de servir de inmediato.
 *
 * Importante: NO es un @Component/@Bean (Spring Boot lo registraría dos veces); se crea en SecurityConfig.
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    public JwtAuthFilter(JwtService jwtService, UsuarioRepository usuarioRepository) {
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            try {
                AuthUser claims = jwtService.leer(header.substring(7).trim());
                usuarioRepository.findById(claims.id())
                        .filter(Usuario::isActivo)
                        .ifPresent(u -> {
                            AuthUser principal = new AuthUser(u.getId(), u.getTallerId(), u.getUsuario(), u.getRol());
                            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                                    principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + u.getRol().name())));
                            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                            SecurityContextHolder.getContext().setAuthentication(auth);
                        });
            } catch (JwtException | IllegalArgumentException ex) {
                // Token inválido o vencido: se sigue sin autenticar y el punto de entrada responde 401.
            }
        }
        chain.doFilter(request, response);
    }
}
