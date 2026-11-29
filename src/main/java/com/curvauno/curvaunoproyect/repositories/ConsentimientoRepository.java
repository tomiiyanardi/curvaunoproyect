package com.curvauno.curvaunoproyect.repositories;

import com.curvauno.curvaunoproyect.entities.Consentimiento;
import java.util.Optional;
import java.util.List;

public interface ConsentimientoRepository extends BaseRepository<Consentimiento, Long> {
    Optional<Consentimiento> findFirstByUsuarioIdAndFinalidadOrderByIdDesc(Long usuarioId, String finalidad);
    boolean existsByUsuarioIdAndPromocionIdAndFinalidad(Long usuarioId, Long promocionId, String finalidad);
    List<Consentimiento> findByFinalidadOrderByIdDesc(String finalidad);
    List<Consentimiento> findByPromocionIdAndFinalidadOrderByIdDesc(Long promocionId, String finalidad);
    void deleteByUsuarioId(Long usuarioId);
}
