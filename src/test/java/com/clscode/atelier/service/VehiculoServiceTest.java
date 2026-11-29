package com.clscode.atelier.service;

import com.clscode.atelier.dto.VehiculoRequest;
import com.clscode.atelier.dto.VehiculoResponse;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.Rol;
import com.clscode.atelier.model.TipoVehiculo;
import com.clscode.atelier.model.Vehiculo;
import com.clscode.atelier.repository.VehiculoRepository;
import com.clscode.atelier.security.AuthUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VehiculoServiceTest {

    @Mock
    private VehiculoRepository repository;

    private VehiculoService service;

    private final AuthUser mecanico = new AuthUser("u2", "t1", "carlos", Rol.MECANICO);

    @BeforeEach
    void preparar() {
        service = new VehiculoService(repository);
        when(repository.save(any(Vehiculo.class))).thenAnswer(inv -> {
            Vehiculo v = inv.getArgument(0);
            if (v.getId() == null) {
                v.setId("v1");
            }
            return v;
        });
    }

    private static VehiculoRequest request(String placa, Integer anio) {
        return new VehiculoRequest(placa, "  Chevrolet ", "Spark", anio, " ", 85_000, TipoVehiculo.AUTOMOVIL);
    }

    private static Vehiculo existente(String id, String placa) {
        Vehiculo v = new Vehiculo();
        v.setId(id);
        v.setTallerId("t1");
        v.setPlaca(placa);
        v.setMarca("Renault");
        v.setTipo(TipoVehiculo.AUTOMOVIL);
        return v;
    }

    @Test
    void normalizaLaPlacaYLimpiaLosCampos() {
        VehiculoResponse res = service.crear(mecanico, request(" abc-123 ", 2015));

        assertEquals("ABC123", res.placa());
        assertEquals("Chevrolet", res.marca());
        assertNull(res.color());
        assertEquals(TipoVehiculo.AUTOMOVIL, res.tipo());
    }

    @Test
    void aceptaPlacaDeMoto() {
        VehiculoResponse res = service.crear(mecanico, request("abc12d", null));

        assertEquals("ABC12D", res.placa());
    }

    @Test
    void rechazaUnaPlacaConFormatoInvalido() {
        ApiException ex = assertThrows(ApiException.class, () -> service.crear(mecanico, request("AB", 2015)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void rechazaUnAnioMuyPosterior() {
        ApiException ex = assertThrows(ApiException.class, () -> service.crear(mecanico, request("ABC123", 2999)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void rechazaUnaPlacaYaRegistradaEnElTaller() {
        when(repository.existsByTallerIdAndPlaca("t1", "ABC123")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> service.crear(mecanico, request("ABC-123", 2015)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void buscarPorPlacaEncuentraElVehiculo() {
        when(repository.findByTallerIdAndPlaca("t1", "ABC123")).thenReturn(Optional.of(existente("v1", "ABC123")));

        VehiculoResponse res = service.buscarPorPlaca(mecanico, "abc 123");

        assertEquals("v1", res.id());
    }

    @Test
    void buscarUnaPlacaInexistenteResponde404() {
        ApiException ex = assertThrows(ApiException.class, () -> service.buscarPorPlaca(mecanico, "ZZZ999"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void unVehiculoDeOtroTallerNoExiste() {
        ApiException ex = assertThrows(ApiException.class, () -> service.obtener(mecanico, "ajeno"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void actualizarNoPermiteLaPlacaDeOtroVehiculo() {
        when(repository.findByIdAndTallerId("v1", "t1")).thenReturn(Optional.of(existente("v1", "ABC123")));
        when(repository.existsByTallerIdAndPlaca("t1", "XYZ987")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.actualizar(mecanico, "v1", request("XYZ987", 2015)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void actualizarConLaMismaPlacaNoEsConflicto() {
        when(repository.findByIdAndTallerId("v1", "t1")).thenReturn(Optional.of(existente("v1", "ABC123")));
        when(repository.existsByTallerIdAndPlaca("t1", "ABC123")).thenReturn(true);

        VehiculoResponse res = service.actualizar(mecanico, "v1", request("abc123", 2016));

        assertEquals("ABC123", res.placa());
        assertEquals(2016, res.anio());
    }
}
