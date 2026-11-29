package com.clscode.atelier.security;

import com.clscode.atelier.model.Rol;
import com.clscode.atelier.model.Usuario;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class JwtServiceTest {

    private static final String SECRET = "una-clave-de-pruebas-con-mas-de-32-caracteres";

    private static Usuario usuarioDePrueba() {
        Usuario u = new Usuario();
        u.setId("u1");
        u.setTallerId("t1");
        u.setUsuario("juan");
        u.setRol(Rol.DUENO);
        return u;
    }

    @Test
    void generaYLeeUnToken() {
        JwtService service = new JwtService(SECRET, 60);

        JwtService.Token token = service.generar(usuarioDePrueba());
        AuthUser leido = service.leer(token.valor());

        assertNotNull(token.expiraEn());
        assertEquals("u1", leido.id());
        assertEquals("t1", leido.tallerId());
        assertEquals("juan", leido.usuario());
        assertEquals(Rol.DUENO, leido.rol());
    }

    @Test
    void rechazaUnTokenFirmadoConOtraClave() {
        JwtService emisor = new JwtService(SECRET, 60);
        JwtService otro = new JwtService("otra-clave-distinta-de-pruebas-con-32-caracteres", 60);

        String token = emisor.generar(usuarioDePrueba()).valor();

        assertThrows(JwtException.class, () -> otro.leer(token));
    }

    @Test
    void rechazaUnTokenVencido() {
        JwtService service = new JwtService(SECRET, -1);

        String token = service.generar(usuarioDePrueba()).valor();

        assertThrows(JwtException.class, () -> service.leer(token));
    }

    @Test
    void exigeUnaClaveDeAlMenos32Caracteres() {
        assertThrows(IllegalStateException.class, () -> new JwtService("corta", 60));
        assertThrows(IllegalStateException.class, () -> new JwtService("", 60));
    }
}
