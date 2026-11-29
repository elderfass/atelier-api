package com.clscode.atelier.service;

import com.clscode.atelier.dto.TallerRequest;
import com.clscode.atelier.dto.TallerResponse;
import com.clscode.atelier.exception.ApiException;
import com.clscode.atelier.model.Taller;
import com.clscode.atelier.repository.TallerRepository;
import com.clscode.atelier.security.AuthUser;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class TallerService {

    private final TallerRepository tallerRepository;

    public TallerService(TallerRepository tallerRepository) {
        this.tallerRepository = tallerRepository;
    }

    public TallerResponse obtener(AuthUser actor) {
        return TallerResponse.de(buscar(actor));
    }

    public TallerResponse actualizar(AuthUser actor, TallerRequest req) {
        Taller taller = buscar(actor);
        taller.setNombre(req.nombre().trim());
        taller.setNit(Texto.limpiar(req.nit()));
        taller.setDireccion(Texto.limpiar(req.direccion()));
        taller.setTelefono(Texto.limpiar(req.telefono()));
        taller.setActualizadoEn(Instant.now());
        return TallerResponse.de(tallerRepository.save(taller));
    }

    private Taller buscar(AuthUser actor) {
        return tallerRepository.findById(actor.tallerId())
                .orElseThrow(() -> ApiException.noEncontrado("Taller no encontrado."));
    }
}
