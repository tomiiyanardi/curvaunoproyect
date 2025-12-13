package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.DetalleReserva;
import com.curvauno.curvaunoproyect.repositories.BaseRepository;
import com.curvauno.curvaunoproyect.repositories.DetalleReservaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class DetalleReservaServiceImpl extends BaseServiceImpl<DetalleReserva, Long> implements DetalleReservaService {

    @Autowired
    private DetalleReservaRepository detalleReservaRepository;

    public DetalleReservaServiceImpl(BaseRepository<DetalleReserva, Long> baseRepository) {
        super(baseRepository);
    }
}
