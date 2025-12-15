package com.curvauno.curvaunoproyect.repositories;

import com.curvauno.curvaunoproyect.entities.HorarioAtencion;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface HorarioAtencionRepository extends BaseRepository<HorarioAtencion, Long> {

    // Buscar días abiertos entre dos fechas (ej: del 1 al 31 del mes)
    List<HorarioAtencion> findByFechaBetweenAndCerradoFalseOrderByFechaAsc(LocalDate inicio, LocalDate fin);

    // Buscar un día específico (para validar)
    HorarioAtencion findByFecha(LocalDate fecha);

}