package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Simulador;
import com.curvauno.curvaunoproyect.repositories.BaseRepository;
import com.curvauno.curvaunoproyect.repositories.SimuladorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class SimuladorServiceImpl extends BaseServiceImpl<Simulador, Long> implements SimuladorService {

    @Autowired
    private SimuladorRepository simuladorRepository;

    public SimuladorServiceImpl(BaseRepository<Simulador, Long> baseRepository) {
        super(baseRepository);
    }
}
