package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Configuracion;
import com.curvauno.curvaunoproyect.repositories.BaseRepository;
import com.curvauno.curvaunoproyect.repositories.ConfiguracionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ConfiguracionServiceImpl extends BaseServiceImpl<Configuracion, Long> implements ConfiguracionService {

    @Autowired
    private ConfiguracionRepository configuracionRepository;

    public ConfiguracionServiceImpl(BaseRepository<Configuracion, Long> baseRepository) {
        super(baseRepository);
    }
}