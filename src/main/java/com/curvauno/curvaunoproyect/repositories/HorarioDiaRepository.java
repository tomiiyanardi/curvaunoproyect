package com.curvauno.curvaunoproyect.repositories;

import com.curvauno.curvaunoproyect.entities.HorarioDia;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HorarioDiaRepository extends JpaRepository<HorarioDia, Long> {

    List<HorarioDia> findAllByOrderByDiaNumeroAsc();
}