package com.clscode.atelier.repository;

import com.clscode.atelier.model.Taller;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface TallerRepository extends MongoRepository<Taller, String> {
}
