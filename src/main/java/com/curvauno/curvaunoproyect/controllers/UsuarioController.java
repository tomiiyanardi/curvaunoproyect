package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.services.UsuarioServiceImpl;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@CrossOrigin(origins = "*") // Permite peticiones desde cualquier lado (útil para frontend)
@RequestMapping(path = "api/usuarios")
public class UsuarioController extends BaseControllerImpl<Usuario, UsuarioServiceImpl> {
    
}