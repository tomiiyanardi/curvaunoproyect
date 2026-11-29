package com.curvauno.curvaunoproyect.repositories;

import com.curvauno.curvaunoproyect.entities.ItemMercado;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface ItemMercadoRepository extends BaseRepository<ItemMercado, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from ItemMercado i where i.id = :id")
    Optional<ItemMercado> bloquear(@Param("id") Long id);

    Optional<ItemMercado> findByTipoEspecial(String tipoEspecial);
}
