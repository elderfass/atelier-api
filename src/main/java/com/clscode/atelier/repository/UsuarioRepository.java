package com.clscode.atelier.repository;

import com.clscode.atelier.model.Usuario;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends MongoRepository<Usuario, String> {

    Optional<Usuario> findByUsuario(String usuario);

    boolean existsByUsuario(String usuario);

    List<Usuario> findByTallerIdOrderByCreadoEnAsc(String tallerId);

    /** Búsqueda siempre acotada al taller: un id de otro taller se comporta como si no existiera. */
    Optional<Usuario> findByIdAndTallerId(String id, String tallerId);
}
