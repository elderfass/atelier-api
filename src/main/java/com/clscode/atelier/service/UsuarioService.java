package com.clscode.atelier.service;

import com.clscode.atelier.dto.CrearUsuarioRequest;
import com.clscode.atelier.dto.UsuarioResponse;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.Rol;
import com.clscode.atelier.model.Usuario;
import com.clscode.atelier.repository.UsuarioRepository;
import com.clscode.atelier.security.AuthUser;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/** Gestión de las cuentas del equipo del taller. Solo la usa el dueño (se exige en el controller). */
@Service
public class UsuarioService {

    private static final String MSG_USUARIO_EXISTE = "El usuario ya existe. Elige otro nombre de usuario.";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UsuarioResponse crearMecanico(AuthUser actor, CrearUsuarioRequest req) {
        String nombreUsuario = Texto.normalizarUsuario(req.usuario());
        if (usuarioRepository.existsByUsuario(nombreUsuario)) {
            throw ApiException.conflicto(MSG_USUARIO_EXISTE);
        }
        Usuario mecanico = new Usuario();
        mecanico.setTallerId(actor.tallerId());
        mecanico.setUsuario(nombreUsuario);
        mecanico.setNombreCompleto(req.nombreCompleto().trim());
        mecanico.setContrasenaHash(passwordEncoder.encode(req.contrasena()));
        mecanico.setRol(Rol.MECANICO);
        mecanico.setActivo(true);
        mecanico.setCreadoEn(Instant.now());
        try {
            mecanico = usuarioRepository.save(mecanico);
        } catch (DuplicateKeyException e) {
            throw ApiException.conflicto(MSG_USUARIO_EXISTE);
        }
        return UsuarioResponse.de(mecanico);
    }

    public List<UsuarioResponse> listar(AuthUser actor) {
        return usuarioRepository.findByTallerIdOrderByCreadoEnAsc(actor.tallerId()).stream()
                .map(UsuarioResponse::de)
                .toList();
    }

    public UsuarioResponse cambiarActivo(AuthUser actor, String id, boolean activo) {
        Usuario objetivo = buscarEnMiTaller(actor, id);
        if (objetivo.getId().equals(actor.id())) {
            throw ApiException.peticionInvalida("No puedes cambiar el estado de tu propia cuenta.");
        }
        objetivo.setActivo(activo);
        if (activo) {
            objetivo.setIntentosFallidos(0);
            objetivo.setBloqueadoHasta(null);
        }
        return UsuarioResponse.de(usuarioRepository.save(objetivo));
    }

    /** El dueño define una contraseña nueva para un mecánico (por ejemplo, si la olvidó). También lo desbloquea. */
    public void restablecerContrasena(AuthUser actor, String id, String contrasenaNueva) {
        Usuario objetivo = buscarEnMiTaller(actor, id);
        if (objetivo.getRol() != Rol.MECANICO) {
            throw ApiException.peticionInvalida(
                    "Solo se puede restablecer la contraseña de un mecánico. Para la tuya usa 'cambiar contraseña'.");
        }
        objetivo.setContrasenaHash(passwordEncoder.encode(contrasenaNueva));
        objetivo.setIntentosFallidos(0);
        objetivo.setBloqueadoHasta(null);
        usuarioRepository.save(objetivo);
    }

    private Usuario buscarEnMiTaller(AuthUser actor, String id) {
        return usuarioRepository.findByIdAndTallerId(id, actor.tallerId())
                .orElseThrow(() -> ApiException.noEncontrado("Usuario no encontrado."));
    }
}
