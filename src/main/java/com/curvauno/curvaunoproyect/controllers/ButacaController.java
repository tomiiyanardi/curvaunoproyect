package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Butaca;
import com.curvauno.curvaunoproyect.services.ButacaServiceImpl;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@CrossOrigin(origins = "*") // Permite peticiones desde cualquier lado (útil para frontend)
@RequestMapping(path = "api/butacas")
public class ButacaController extends BaseControllerImpl<Butaca, ButacaServiceImpl> {

}