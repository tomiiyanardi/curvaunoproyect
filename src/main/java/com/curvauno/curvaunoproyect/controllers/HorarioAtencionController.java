package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.HorarioAtencion;
import com.curvauno.curvaunoproyect.repositories.HorarioAtencionRepository;
import com.curvauno.curvaunoproyect.services.HorarioAtencionServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping(path = "api/horarioAtencion")
public class HorarioAtencionController extends BaseControllerImpl<HorarioAtencion, HorarioAtencionServiceImpl> {

    // Inyectamos el repositorio para hacer la consulta personalizada
    @Autowired
    private HorarioAtencionRepository horarioAtencionRepository;

    // Endpoint: GET /api/horarioAtencion/mes?anio=2025&mes=12
    @GetMapping("/mes")
    public ResponseEntity<List<HorarioAtencion>> obtenerHorariosDelMes(
            @RequestParam int anio,
            @RequestParam int mes
    ) {
        try {
            // 1. Calculamos el primer día del mes (ej: 01/12/2025)
            LocalDate inicio = LocalDate.of(anio, mes, 1);

            // 2. Calculamos el último día del mes (ej: 31/12/2025)
            LocalDate fin = inicio.withDayOfMonth(inicio.lengthOfMonth());

            // 3. Buscamos los días abiertos en ese rango
            // IMPORTANTE: Este método debe existir en tu HorarioAtencionRepository (ver nota abajo)
            List<HorarioAtencion> diasAbiertos = horarioAtencionRepository.findByFechaBetweenAndCerradoFalseOrderByFechaAsc(inicio, fin);

            return ResponseEntity.ok(diasAbiertos);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().build();
        }
    }
}