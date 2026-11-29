package com.clscode.atelier.service;

import com.clscode.atelier.dto.ServicioRequest;
import com.clscode.atelier.dto.ServicioResponse;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.Rol;
import com.clscode.atelier.model.Servicio;
import com.clscode.atelier.repository.ServicioRepository;
import com.clscode.atelier.security.AuthUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ServicioServiceTest {

    @Mock
    private ServicioRepository repository;

    private ServicioService service;

    private final AuthUser dueno = new AuthUser("u1", "t1", "juan", Rol.DUENO);
    private final AuthUser mecanico = new AuthUser("u2", "t1", "carlos", Rol.MECANICO);

    @BeforeEach
    void preparar() {
        service = new ServicioService(repository);
        when(repository.save(any(Servicio.class))).thenAnswer(inv -> {
            Servicio s = inv.getArgument(0);
            if (s.getId() == null) {
                s.setId("s1");
            }
            return s;
        });
    }

    private Servicio servicio(String id, boolean activo) {
        Servicio s = new Servicio();
        s.setId(id);
        s.setTallerId("t1");
        s.setNombre("Alineación");
        s.setNombreClave("alineación");
        s.setPrecio(50_000L);
        s.setActivo(activo);
        return s;
    }

    @Test
    void creaElServicioConNombreLimpioYClave() {
        ServicioResponse res = service.crear(dueno, new ServicioRequest("  Cambio   de aceite ", 80_000L));

        assertEquals("Cambio de aceite", res.nombre());
        assertEquals(80_000L, res.precio());
        assertEquals(true, res.activo());
    }

    @Test
    void rechazaUnNombreRepetidoSinImportarMayusculas() {
        when(repository.existsByTallerIdAndNombreClave("t1", "cambio de aceite")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.crear(dueno, new ServicioRequest("CAMBIO DE  ACEITE", 80_000L)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void elMecanicoSoloVeServiciosActivos() {
        when(repository.findByTallerIdAndActivoTrueOrderByNombreClaveAsc("t1"))
                .thenReturn(List.of(servicio("s1", true)));

        List<ServicioResponse> lista = service.listar(mecanico, true);

        assertEquals(1, lista.size());
        verify(repository, never()).findByTallerIdOrderByNombreClaveAsc("t1");
    }

    @Test
    void elDuenoPuedePedirTambienLosDesactivados() {
        when(repository.findByTallerIdOrderByNombreClaveAsc("t1"))
                .thenReturn(List.of(servicio("s1", true), servicio("s2", false)));

        List<ServicioResponse> lista = service.listar(dueno, true);

        assertEquals(2, lista.size());
    }

    @Test
    void elMecanicoNoVeUnServicioDesactivado() {
        when(repository.findByIdAndTallerId("s2", "t1")).thenReturn(Optional.of(servicio("s2", false)));

        ApiException ex = assertThrows(ApiException.class, () -> service.obtener(mecanico, "s2"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void unServicioDeOtroTallerNoExiste() {
        ApiException ex = assertThrows(ApiException.class, () -> service.obtener(dueno, "ajeno"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void actualizarCambiaNombreYPrecio() {
        when(repository.findByIdAndTallerId("s1", "t1")).thenReturn(Optional.of(servicio("s1", true)));

        ServicioResponse res = service.actualizar(dueno, "s1", new ServicioRequest("Alineación y balanceo", 90_000L));

        assertEquals("Alineación y balanceo", res.nombre());
        assertEquals(90_000L, res.precio());
    }

    @Test
    void actualizarNoPermiteElNombreDeOtroServicio() {
        when(repository.findByIdAndTallerId("s1", "t1")).thenReturn(Optional.of(servicio("s1", true)));
        when(repository.existsByTallerIdAndNombreClaveAndIdNot("t1", "balanceo", "s1")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.actualizar(dueno, "s1", new ServicioRequest("Balanceo", 30_000L)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }
}
