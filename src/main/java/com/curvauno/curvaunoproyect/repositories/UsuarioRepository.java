package com.curvauno.curvaunoproyect.repositories;

import com.curvauno.curvaunoproyect.entities.Usuario;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public interface UsuarioRepository extends BaseRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);
}