package com.curvauno.curvaunoproyect.repositories;

import com.curvauno.curvaunoproyect.entities.Canje;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CanjeRepository extends BaseRepository<Canje, Long> {
    Optional<Canje> findByUsuarioIdAndOperacion(Long usuarioId, UUID operacion);
    List<Canje> findByUsuarioIdOrderByIdDesc(Long usuarioId);
    List<Canje> findByUsuarioIdAndEntregadoEnIsNull(Long usuarioId);
    List<Canje> findByReservaIdIn(List<Long> reservaIds);
    void deleteByUsuarioId(Long usuarioId);

    @Query("select c.usuarioId from Canje c where c.id = :id")
    Optional<Long> buscarTitular(@Param("id") Long id);
}
