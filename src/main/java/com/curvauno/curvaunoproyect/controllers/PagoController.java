package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Pago;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.curvauno.curvaunoproyect.services.PagoServiceImpl;

@RestController
@CrossOrigin(origins = "*") // Permite peticiones desde cualquier lado (útil para frontend)
@RequestMapping(path = "api/pagos")
public class PagoController extends BaseControllerImpl<Pago, PagoServiceImpl> {

}
