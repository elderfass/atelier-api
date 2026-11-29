package com.clscode.atelier.repository;

import com.clscode.atelier.model.Servicio;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ServicioRepository extends MongoRepository<Servicio, String> {

    Optional<Servicio> findByIdAndTallerId(String id, String tallerId);

    List<Servicio> findByTallerIdOrderByNombreClaveAsc(String tallerId);

    List<Servicio> findByTallerIdAndActivoTrueOrderByNombreClaveAsc(String tallerId);

    boolean existsByTallerIdAndNombreClave(String tallerId, String nombreClave);

    boolean existsByTallerIdAndNombreClaveAndIdNot(String tallerId, String nombreClave, String id);
}
