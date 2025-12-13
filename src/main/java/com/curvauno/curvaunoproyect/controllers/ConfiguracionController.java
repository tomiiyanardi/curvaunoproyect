package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Configuracion;
import com.curvauno.curvaunoproyect.services.ConfiguracionServiceImpl;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@CrossOrigin(origins = "*") // Permite peticiones desde cualquier lado (útil para frontend)
@RequestMapping(path = "api/configuracion")
public class ConfiguracionController extends BaseControllerImpl<Configuracion, ConfiguracionServiceImpl> {

}
