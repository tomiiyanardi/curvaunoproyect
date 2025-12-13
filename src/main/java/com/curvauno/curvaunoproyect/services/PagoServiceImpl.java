package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Pago;
import com.curvauno.curvaunoproyect.repositories.BaseRepository;
import com.curvauno.curvaunoproyect.repositories.PagoRepository;
import com.curvauno.curvaunoproyect.services.BaseServiceImpl;
import com.curvauno.curvaunoproyect.services.PagoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class PagoServiceImpl extends BaseServiceImpl<Pago, Long> implements PagoService {

    @Autowired
    private PagoRepository pagoRepository;

    public PagoServiceImpl(BaseRepository<Pago, Long> baseRepository) {
        super(baseRepository);
    }

}