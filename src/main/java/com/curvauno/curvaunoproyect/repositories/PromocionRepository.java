package com.curvauno.curvaunoproyect.repositories;

import com.curvauno.curvaunoproyect.entities.Promocion;
import java.util.Optional;
import java.time.LocalDate;

public interface PromocionRepository extends BaseRepository<Promocion, Long> {
    Optional<Promocion> findFirstByOrderByIdDesc();
    Optional<Promocion> findFirstByDesdeLessThanEqualAndHastaGreaterThanEqualOrderByIdDesc(LocalDate desde, LocalDate hasta);
}
