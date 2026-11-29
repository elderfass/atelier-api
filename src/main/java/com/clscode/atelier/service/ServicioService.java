package com.clscode.atelier.service;

import com.clscode.atelier.dto.ServicioRequest;
import com.clscode.atelier.dto.ServicioResponse;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.Rol;
import com.clscode.atelier.model.Servicio;
import com.clscode.atelier.repository.ServicioRepository;
import com.clscode.atelier.security.AuthUser;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Catálogo de servicios y precios (RF-02 / CU-02).
 * Cambiar un precio solo afecta facturas nuevas: las facturas copiarán el precio al momento de crearlas.
 */
@Service
public class ServicioService {

    private static final String MSG_DUPLICADO = "Ya existe un servicio con ese nombre. Usa otro nombre.";

    private final ServicioRepository servicioRepository;

    public ServicioService(ServicioRepository servicioRepository) {
        this.servicioRepository = servicioRepository;
    }

    public ServicioResponse crear(AuthUser actor, ServicioRequest req) {
        String clave = Texto.claveNombre(req.nombre());
        if (servicioRepository.existsByTallerIdAndNombreClave(actor.tallerId(), clave)) {
            throw ApiException.conflicto(MSG_DUPLICADO);
        }
        Instant ahora = Instant.now();
        Servicio servicio = new Servicio();
        servicio.setTallerId(actor.tallerId());
        servicio.setNombre(Texto.normalizarEspacios(req.nombre()));
        servicio.setNombreClave(clave);
        servicio.setPrecio(req.precio());
        servicio.setActivo(true);
        servicio.setCreadoEn(ahora);
        servicio.setActualizadoEn(ahora);
        return ServicioResponse.de(guardar(servicio));
    }

    /** El mecánico solo ve servicios activos; el dueño puede pedir también los desactivados. */
    public List<ServicioResponse> listar(AuthUser actor, boolean incluirInactivos) {
        boolean todos = incluirInactivos && actor.rol() == Rol.DUENO;
        List<Servicio> servicios = todos
                ? servicioRepository.findByTallerIdOrderByNombreClaveAsc(actor.tallerId())
                : servicioRepository.findByTallerIdAndActivoTrueOrderByNombreClaveAsc(actor.tallerId());
        return servicios.stream().map(ServicioResponse::de).toList();
    }

    public ServicioResponse obtener(AuthUser actor, String id) {
        Servicio servicio = buscar(actor, id);
        if (!servicio.isActivo() && actor.rol() != Rol.DUENO) {
            throw ApiException.noEncontrado("Servicio no encontrado.");
        }
        return ServicioResponse.de(servicio);
    }

    public ServicioResponse actualizar(AuthUser actor, String id, ServicioRequest req) {
        Servicio servicio = buscar(actor, id);
        String clave = Texto.claveNombre(req.nombre());
        if (servicioRepository.existsByTallerIdAndNombreClaveAndIdNot(actor.tallerId(), clave, servicio.getId())) {
            throw ApiException.conflicto(MSG_DUPLICADO);
        }
        servicio.setNombre(Texto.normalizarEspacios(req.nombre()));
        servicio.setNombreClave(clave);
        servicio.setPrecio(req.precio());
        servicio.setActualizadoEn(Instant.now());
        return ServicioResponse.de(guardar(servicio));
    }

    public ServicioResponse cambiarActivo(AuthUser actor, String id, boolean activo) {
        Servicio servicio = buscar(actor, id);
        servicio.setActivo(activo);
        servicio.setActualizadoEn(Instant.now());
        return ServicioResponse.de(guardar(servicio));
    }

    private Servicio buscar(AuthUser actor, String id) {
        return servicioRepository.findByIdAndTallerId(id, actor.tallerId())
                .orElseThrow(() -> ApiException.noEncontrado("Servicio no encontrado."));
    }

    private Servicio guardar(Servicio servicio) {
        try {
            return servicioRepository.save(servicio);
        } catch (DuplicateKeyException e) {
            throw ApiException.conflicto(MSG_DUPLICADO);
        }
    }
}
