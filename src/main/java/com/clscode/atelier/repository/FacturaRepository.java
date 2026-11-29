package com.clscode.atelier.repository;

import com.clscode.atelier.model.Factura;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface FacturaRepository extends MongoRepository<Factura, String> {

    Optional<Factura> findByIdAndTallerId(String id, String tallerId);

    Optional<Factura> findByTallerIdAndNumero(String tallerId, Long numero);
}
