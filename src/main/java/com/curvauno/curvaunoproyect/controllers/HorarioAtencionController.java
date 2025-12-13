package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.HorarioAtencion;
import com.curvauno.curvaunoproyect.services.HorarioAtencionServiceImpl;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@CrossOrigin(origins = "*") // Permite peticiones desde cualquier lado (útil para frontend)
@RequestMapping(path = "api/horarioAtencion")
public class HorarioAtencionController extends BaseControllerImpl<HorarioAtencion, HorarioAtencionServiceImpl> {

}
