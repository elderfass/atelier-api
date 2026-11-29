package com.clscode.atelier.service;

import com.clscode.atelier.dto.AuthResponse;
import com.clscode.atelier.dto.LoginRequest;
import com.clscode.atelier.dto.RegistroTallerRequest;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.Rol;
import com.clscode.atelier.model.Taller;
import com.clscode.atelier.model.Usuario;
import com.clscode.atelier.repository.TallerRepository;
import com.clscode.atelier.repository.UsuarioRepository;
import com.clscode.atelier.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    @Mock
    private TallerRepository tallerRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private AuthService service;

    @BeforeEach
    void preparar() {
        JwtService jwt = new JwtService("una-clave-de-pruebas-con-mas-de-32-caracteres", 60);
        service = new AuthService(tallerRepository, usuarioRepository, encoder, jwt);

        when(tallerRepository.save(any(Taller.class))).thenAnswer(inv -> {
            Taller t = inv.getArgument(0);
            t.setId("t1");
            return t;
        });
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            if (u.getId() == null) {
                u.setId("u1");
            }
            return u;
        });
    }

    private Usuario usuarioExistente(String contrasena) {
        Usuario u = new Usuario();
        u.setId("u1");
        u.setTallerId("t1");
        u.setUsuario("juan");
        u.setRol(Rol.DUENO);
        u.setActivo(true);
        u.setContrasenaHash(encoder.encode(contrasena));
        u.setCreadoEn(Instant.now());
        when(usuarioRepository.findByUsuario("juan")).thenReturn(Optional.of(u));
        return u;
    }

    @Test
    void registraTallerYDuenoConContrasenaCifrada() {
        when(usuarioRepository.existsByUsuario("juan")).thenReturn(false);

        AuthResponse res = service.registrar(new RegistroTallerRequest(
                "Taller El Pistón", "900123456", "Calle 1 # 2-3", "3001234567",
                "Juan Pérez", "Juan", "Clave12345"));

        assertNotNull(res.token());
        assertEquals("Bearer", res.tipo());
        assertEquals("juan", res.usuario().usuario());
        assertEquals(Rol.DUENO, res.usuario().rol());
        assertEquals("t1", res.usuario().tallerId());
    }

    @Test
    void noPermiteRegistrarUnUsuarioQueYaExiste() {
        when(usuarioRepository.existsByUsuario("juan")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> service.registrar(new RegistroTallerRequest(
                "Taller", null, null, null, "Juan", "JUAN", "Clave12345")));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void loginCorrectoDevuelveToken() {
        usuarioExistente("Clave12345");

        AuthResponse res = service.login(new LoginRequest("Juan", "Clave12345"));

        assertNotNull(res.token());
        assertEquals(Rol.DUENO, res.usuario().rol());
    }

    @Test
    void usuarioInexistenteResponde401() {
        when(usuarioRepository.findByUsuario("nadie")).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> service.login(new LoginRequest("nadie", "x")));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    @Test
    void bloqueaLaCuentaTrasCincoIntentosFallidos() {
        Usuario u = usuarioExistente("Clave12345");

        for (int i = 0; i < AuthService.MAX_INTENTOS; i++) {
            ApiException ex = assertThrows(ApiException.class,
                    () -> service.login(new LoginRequest("juan", "incorrecta")));
            assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
        }
        assertNotNull(u.getBloqueadoHasta());

        // Aun con la contraseña correcta, mientras dure el bloqueo no entra.
        ApiException bloqueado = assertThrows(ApiException.class,
                () -> service.login(new LoginRequest("juan", "Clave12345")));
        assertEquals(HttpStatus.LOCKED, bloqueado.getStatus());
    }

    @Test
    void unLoginCorrectoReiniciaLosIntentosFallidos() {
        Usuario u = usuarioExistente("Clave12345");

        assertThrows(ApiException.class, () -> service.login(new LoginRequest("juan", "incorrecta")));
        assertNotEquals(0, u.getIntentosFallidos());

        service.login(new LoginRequest("juan", "Clave12345"));

        assertEquals(0, u.getIntentosFallidos());
        assertNull(u.getBloqueadoHasta());
    }

    @Test
    void unaCuentaDesactivadaNoPuedeEntrar() {
        Usuario u = usuarioExistente("Clave12345");
        u.setActivo(false);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.login(new LoginRequest("juan", "Clave12345")));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        assertFalse(u.isActivo());
    }
}
