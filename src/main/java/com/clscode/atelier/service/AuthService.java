package com.clscode.atelier.service;

import com.clscode.atelier.dto.AuthResponse;
import com.clscode.atelier.dto.CambiarContrasenaRequest;
import com.clscode.atelier.dto.LoginRequest;
import com.clscode.atelier.dto.RegistroTallerRequest;
import com.clscode.atelier.dto.UsuarioResponse;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.Rol;
import com.clscode.atelier.model.Taller;
import com.clscode.atelier.model.Usuario;
import com.clscode.atelier.repository.TallerRepository;
import com.clscode.atelier.repository.UsuarioRepository;
import com.clscode.atelier.security.AuthUser;
import com.clscode.atelier.security.JwtService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class AuthService {

    static final int MAX_INTENTOS = 5;
    static final Duration DURACION_BLOQUEO = Duration.ofMinutes(15);
    private static final String MSG_CREDENCIALES = "Usuario o contraseña incorrectos.";
    private static final String MSG_USUARIO_EXISTE = "El usuario ya existe. Elige otro nombre de usuario.";

    private final TallerRepository tallerRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(TallerRepository tallerRepository,
                       UsuarioRepository usuarioRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.tallerRepository = tallerRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /** CU-01: el dueño crea su cuenta junto con el perfil de su taller. */
    public AuthResponse registrar(RegistroTallerRequest req) {
        String nombreUsuario = Texto.normalizarUsuario(req.usuario());
        if (usuarioRepository.existsByUsuario(nombreUsuario)) {
            throw ApiException.conflicto(MSG_USUARIO_EXISTE);
        }

        Instant ahora = Instant.now();

        Taller taller = new Taller();
        taller.setNombre(req.nombreTaller().trim());
        taller.setNit(Texto.limpiar(req.nit()));
        taller.setDireccion(Texto.limpiar(req.direccion()));
        taller.setTelefono(Texto.limpiar(req.telefono()));
        taller.setCreadoEn(ahora);
        taller.setActualizadoEn(ahora);
        taller = tallerRepository.save(taller);

        Usuario dueno = new Usuario();
        dueno.setTallerId(taller.getId());
        dueno.setUsuario(nombreUsuario);
        dueno.setNombreCompleto(req.nombreCompleto().trim());
        dueno.setContrasenaHash(passwordEncoder.encode(req.contrasena()));
        dueno.setRol(Rol.DUENO);
        dueno.setActivo(true);
        dueno.setCreadoEn(ahora);
        try {
            dueno = usuarioRepository.save(dueno);
        } catch (DuplicateKeyException e) {
            // Dos registros simultáneos con el mismo usuario: se deshace el taller huérfano.
            tallerRepository.deleteById(taller.getId());
            throw ApiException.conflicto(MSG_USUARIO_EXISTE);
        }
        return respuesta(dueno);
    }

    /** CU-01: inicio de sesión, con bloqueo temporal tras varios intentos fallidos. */
    public AuthResponse login(LoginRequest req) {
        Usuario usuario = usuarioRepository.findByUsuario(Texto.normalizarUsuario(req.usuario()))
                .orElseThrow(() -> ApiException.noAutorizado(MSG_CREDENCIALES));

        Instant ahora = Instant.now();
        if (usuario.getBloqueadoHasta() != null && usuario.getBloqueadoHasta().isAfter(ahora)) {
            throw ApiException.bloqueado(
                    "Cuenta bloqueada temporalmente por varios intentos fallidos. Intenta de nuevo en unos minutos.");
        }

        if (!passwordEncoder.matches(req.contrasena(), usuario.getContrasenaHash())) {
            int intentos = usuario.getIntentosFallidos() + 1;
            if (intentos >= MAX_INTENTOS) {
                usuario.setBloqueadoHasta(ahora.plus(DURACION_BLOQUEO));
                usuario.setIntentosFallidos(0);
            } else {
                usuario.setIntentosFallidos(intentos);
            }
            usuarioRepository.save(usuario);
            throw ApiException.noAutorizado(MSG_CREDENCIALES);
        }

        if (!usuario.isActivo()) {
            throw ApiException.prohibido("La cuenta está desactivada. Habla con el dueño del taller.");
        }

        if (usuario.getIntentosFallidos() != 0 || usuario.getBloqueadoHasta() != null) {
            usuario.setIntentosFallidos(0);
            usuario.setBloqueadoHasta(null);
            usuarioRepository.save(usuario);
        }
        return respuesta(usuario);
    }

    public UsuarioResponse perfil(AuthUser actor) {
        Usuario usuario = usuarioRepository.findByIdAndTallerId(actor.id(), actor.tallerId())
                .orElseThrow(() -> ApiException.noEncontrado("Usuario no encontrado."));
        return UsuarioResponse.de(usuario);
    }

    public void cambiarContrasena(AuthUser actor, CambiarContrasenaRequest req) {
        Usuario usuario = usuarioRepository.findByIdAndTallerId(actor.id(), actor.tallerId())
                .orElseThrow(() -> ApiException.noEncontrado("Usuario no encontrado."));
        if (!passwordEncoder.matches(req.contrasenaActual(), usuario.getContrasenaHash())) {
            throw ApiException.peticionInvalida("La contraseña actual es incorrecta.");
        }
        if (req.contrasenaActual().equals(req.contrasenaNueva())) {
            throw ApiException.peticionInvalida("La contraseña nueva debe ser distinta de la actual.");
        }
        usuario.setContrasenaHash(passwordEncoder.encode(req.contrasenaNueva()));
        usuarioRepository.save(usuario);
    }

    private AuthResponse respuesta(Usuario usuario) {
        JwtService.Token token = jwtService.generar(usuario);
        return new AuthResponse(token.valor(), "Bearer", token.expiraEn(), UsuarioResponse.de(usuario));
    }
}
