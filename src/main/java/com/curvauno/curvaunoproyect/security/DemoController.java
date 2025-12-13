package com.curvauno.curvaunoproyect.security;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/demo")
public class DemoController {

    @GetMapping("/protegido")
    public String rutaProtegida() {
        return "SECRET_DATA: Si lees esto, tu token funciona y la seguridad está activa.";
    }
}