package com.clscode.atelier.service;

import com.clscode.atelier.dto.VehiculoRequest;
import com.clscode.atelier.dto.VehiculoResponse;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.Vehiculo;
import com.clscode.atelier.repository.VehiculoRepository;
import com.clscode.atelier.security.AuthUser;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.regex.Pattern;

/** Registro y consulta de vehículos del taller (RF-03 / CU-03, pasos de vehículo). */
@Service
public class VehiculoService {

    /** Formato flexible a propósito: acepta placas de carro, moto, remolque y antiguas (5 a 7 letras/números). */
    private static final Pattern PLACA = Pattern.compile("^[A-Z0-9]{5,7}$");
    private static final String MSG_PLACA_INVALIDA =
            "La placa debe tener entre 5 y 7 letras o números (por ejemplo ABC123).";
    private static final String MSG_PLACA_REPETIDA = "Ya hay un vehículo registrado con esa placa.";
    private static final int LIMITE_LISTA = 50;

    private final VehiculoRepository vehiculoRepository;

    public VehiculoService(VehiculoRepository vehiculoRepository) {
        this.vehiculoRepository = vehiculoRepository;
    }

    public VehiculoResponse crear(AuthUser actor, VehiculoRequest req) {
        String placa = placaValida(req.placa());
        validarAnio(req.anio());
        if (vehiculoRepository.existsByTallerIdAndPlaca(actor.tallerId(), placa)) {
            throw ApiException.conflicto(MSG_PLACA_REPETIDA);
        }
        Instant ahora = Instant.now();
        Vehiculo vehiculo = new Vehiculo();
        vehiculo.setTallerId(actor.tallerId());
        vehiculo.setCreadoEn(ahora);
        aplicar(vehiculo, req, placa, ahora);
        return VehiculoResponse.de(guardar(vehiculo));
    }

    /** CU-03, paso 2: busca por placa; si no existe responde 404 y el cliente muestra el formulario vacío. */
    public VehiculoResponse buscarPorPlaca(AuthUser actor, String placaIngresada) {
        String placa = placaValida(placaIngresada);
        return vehiculoRepository.findByTallerIdAndPlaca(actor.tallerId(), placa)
                .map(VehiculoResponse::de)
                .orElseThrow(() -> ApiException.noEncontrado("No hay un vehículo registrado con esa placa."));
    }

    /** Lista hasta 50 vehículos; con prefijo de placa filtra los que empiecen así. */
    public List<VehiculoResponse> listar(AuthUser actor, String prefijoPlaca) {
        Pageable limite = PageRequest.of(0, LIMITE_LISTA);
        String prefijo = prefijoPlaca == null ? "" : Texto.normalizarPlaca(prefijoPlaca);
        List<Vehiculo> vehiculos = prefijo.isEmpty()
                ? vehiculoRepository.findByTallerIdOrderByPlacaAsc(actor.tallerId(), limite)
                : vehiculoRepository.findByTallerIdAndPlacaStartingWithOrderByPlacaAsc(
                        actor.tallerId(), prefijo, limite);
        return vehiculos.stream().map(VehiculoResponse::de).toList();
    }

    public VehiculoResponse obtener(AuthUser actor, String id) {
        return VehiculoResponse.de(buscar(actor, id));
    }

    public VehiculoResponse actualizar(AuthUser actor, String id, VehiculoRequest req) {
        Vehiculo vehiculo = buscar(actor, id);
        String placa = placaValida(req.placa());
        validarAnio(req.anio());
        if (!placa.equals(vehiculo.getPlaca())
                && vehiculoRepository.existsByTallerIdAndPlaca(actor.tallerId(), placa)) {
            throw ApiException.conflicto(MSG_PLACA_REPETIDA);
        }
        aplicar(vehiculo, req, placa, Instant.now());
        return VehiculoResponse.de(guardar(vehiculo));
    }

    private void aplicar(Vehiculo vehiculo, VehiculoRequest req, String placa, Instant ahora) {
        vehiculo.setPlaca(placa);
        vehiculo.setMarca(Texto.normalizarEspacios(req.marca()));
        vehiculo.setModelo(Texto.limpiar(req.modelo()));
        vehiculo.setAnio(req.anio());
        vehiculo.setColor(Texto.limpiar(req.color()));
        vehiculo.setKilometraje(req.kilometraje());
        vehiculo.setTipo(req.tipo());
        vehiculo.setActualizadoEn(ahora);
    }

    private Vehiculo buscar(AuthUser actor, String id) {
        return vehiculoRepository.findByIdAndTallerId(id, actor.tallerId())
                .orElseThrow(() -> ApiException.noEncontrado("Vehículo no encontrado."));
    }

    private Vehiculo guardar(Vehiculo vehiculo) {
        try {
            return vehiculoRepository.save(vehiculo);
        } catch (DuplicateKeyException e) {
            throw ApiException.conflicto(MSG_PLACA_REPETIDA);
        }
    }

    private static String placaValida(String placaIngresada) {
        String placa = Texto.normalizarPlaca(placaIngresada);
        if (!PLACA.matcher(placa).matches()) {
            throw ApiException.peticionInvalida(MSG_PLACA_INVALIDA);
        }
        return placa;
    }

    private static void validarAnio(Integer anio) {
        int maximo = Year.now().getValue() + 1;
        if (anio != null && anio > maximo) {
            throw ApiException.peticionInvalida("El año no puede ser mayor a " + maximo + ".");
        }
    }
}
