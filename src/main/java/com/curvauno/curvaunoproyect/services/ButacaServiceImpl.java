package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Butaca;
import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.repositories.BaseRepository;
import com.curvauno.curvaunoproyect.repositories.ButacaRepository;
import com.curvauno.curvaunoproyect.repositories.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ButacaServiceImpl extends BaseServiceImpl<Butaca, Long> implements ButacaService {

    @Autowired
    private ButacaRepository butacaRepository;

    public ButacaServiceImpl(BaseRepository<Butaca, Long> baseRepository) {
        super(baseRepository);
    }
}
