package com.curvauno.curvaunoproyect.repositories;

import com.curvauno.curvaunoproyect.entities.Configuracion;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ConfiguracionRepository extends BaseRepository<Configuracion, Long> {
    Optional<Configuracion> findFirstByOrderByIdAsc();
}
