package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Configuracion;

public interface ConfiguracionService extends BaseService<Configuracion, Long> {
    int puntosPorButaca();
}
