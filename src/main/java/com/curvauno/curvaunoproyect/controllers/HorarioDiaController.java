package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.HorarioDia;
import com.curvauno.curvaunoproyect.repositories.HorarioDiaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/horarios-semanales")
@CrossOrigin(origins = "*")
public class HorarioDiaController {

    @Autowired
    private HorarioDiaRepository repository;

    @GetMapping
    public List<HorarioDia> obtenerHorarios() {
        return repository.findAllByOrderByDiaNumeroAsc();
    }

    @PutMapping("/{id}")
    public HorarioDia actualizarHorario(@PathVariable Long id, @RequestBody HorarioDia horario) {
        HorarioDia existente = repository.findById(id).orElseThrow();
        existente.setAbierto(horario.isAbierto());
        existente.setHoraApertura(horario.getHoraApertura());
        existente.setHoraCierre(horario.getHoraCierre());
        return repository.save(existente);
    }
}