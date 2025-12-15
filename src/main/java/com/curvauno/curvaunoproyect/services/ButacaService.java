package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.dtos.ButacaStatusDto;
import com.curvauno.curvaunoproyect.entities.Butaca;
import java.time.LocalDateTime;
import java.util.List;

public interface ButacaService extends BaseService<Butaca, Long> {

    List<ButacaStatusDto> obtenerDisponibilidad(LocalDateTime inicioSolicitado, Integer duracionHoras);
}