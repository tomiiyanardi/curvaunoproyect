package com.curvauno.curvaunoproyect.repositories;

import com.curvauno.curvaunoproyect.entities.NotificacionAdmin;
import java.util.List;

public interface NotificacionAdminRepository extends BaseRepository<NotificacionAdmin, Long> {
    List<NotificacionAdmin> findTop50ByVistaEnIsNullOrderByIdAsc();
    long countByVistaEnIsNull();
}
