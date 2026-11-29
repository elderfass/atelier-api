package com.clscode.atelier.repository;

import com.clscode.atelier.model.Vehiculo;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface VehiculoRepository extends MongoRepository<Vehiculo, String> {

    Optional<Vehiculo> findByIdAndTallerId(String id, String tallerId);

    Optional<Vehiculo> findByTallerIdAndPlaca(String tallerId, String placa);

    boolean existsByTallerIdAndPlaca(String tallerId, String placa);

    List<Vehiculo> findByTallerIdOrderByPlacaAsc(String tallerId, Pageable pageable);

    List<Vehiculo> findByTallerIdAndPlacaStartingWithOrderByPlacaAsc(String tallerId, String prefijo, Pageable pageable);
}
