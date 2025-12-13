package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.HorarioAtencion;
import com.curvauno.curvaunoproyect.repositories.BaseRepository;
import com.curvauno.curvaunoproyect.repositories.HorarioAtencionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class HorarioAtencionServiceImpl extends BaseServiceImpl<HorarioAtencion, Long> implements HorarioAtencionService {

    @Autowired
    private HorarioAtencionRepository horarioAtencionRepository;

    public HorarioAtencionServiceImpl(BaseRepository<HorarioAtencion, Long> baseRepository) {
        super(baseRepository);
    }
}