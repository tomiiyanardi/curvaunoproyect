package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Configuracion;
import com.curvauno.curvaunoproyect.repositories.ConfiguracionRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ConfiguracionServiceImpl extends BaseServiceImpl<Configuracion, Long> implements ConfiguracionService {

    private final ConfiguracionRepository configuracionRepository;

    public ConfiguracionServiceImpl(ConfiguracionRepository configuracionRepository) {
        super(configuracionRepository);
        this.configuracionRepository = configuracionRepository;
    }

    @Override
    public List<Configuracion> findAll() {
        return configuracionRepository.findAll(Sort.by("id"));
    }

    @Override
    public int puntosPorButaca() {
        return configuracionRepository.findFirstByOrderByIdAsc()
                .map(Configuracion::getPuntosPorButaca)
                .orElse(Configuracion.PUNTOS_POR_BUTACA_PREDETERMINADOS);
    }

    @Override
    @Transactional
    public Configuracion update(Long id, Configuracion datos) {
        Configuracion actual = configuracionRepository.findById(id).orElseThrow();
        if (datos.getPuntosPorButaca() == null) {
            datos.setPuntosPorButaca(actual.getPuntosPorButaca());
        }
        datos.setId(id);
        return configuracionRepository.save(datos);
    }
}
