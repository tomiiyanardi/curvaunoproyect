package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Simulador;
import com.curvauno.curvaunoproyect.services.SimuladorServiceImpl;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@CrossOrigin(origins = "*") // Permite peticiones desde cualquier lado (útil para frontend)
@RequestMapping(path = "api/simuladores")
public class SimuladorController extends BaseControllerImpl<Simulador, SimuladorServiceImpl> {

}