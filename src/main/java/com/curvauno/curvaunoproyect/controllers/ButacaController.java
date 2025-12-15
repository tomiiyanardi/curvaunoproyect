package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.dtos.ButacaStatusDto;
import com.curvauno.curvaunoproyect.entities.Butaca;
import com.curvauno.curvaunoproyect.services.ButacaService;
import com.curvauno.curvaunoproyect.services.ButacaServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping(path = "api/butacas")
@CrossOrigin(origins = "*")
public class ButacaController extends BaseControllerImpl<Butaca, ButacaServiceImpl> {

    @Autowired
    private ButacaService butacaService; // <--- 1. DECLARAMOS LA VARIABLE AQUÍ

    @GetMapping("/disponibilidad")
    public ResponseEntity<List<ButacaStatusDto>> getDisponibilidad(
            @RequestParam("fecha") String fechaStr,
            @RequestParam(value = "horas", defaultValue = "2") Integer duracion
    ) {
        LocalDateTime fechaTurno = LocalDateTime.parse(fechaStr);

        // <--- 2. USAMOS LA VARIABLE QUE ACABAMOS DE DECLARAR (butacaService)
        // No uses "butacaServiceImpl", usa el nombre de la variable de arriba.
        List<ButacaStatusDto> estadoButacas = butacaService.obtenerDisponibilidad(fechaTurno, duracion);

        return ResponseEntity.ok(estadoButacas);
    }
}