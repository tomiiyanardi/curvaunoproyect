package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import com.curvauno.curvaunoproyect.repositories.ReservaRepository;
import com.curvauno.curvaunoproyect.services.ReservaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    @Autowired
    private ReservaRepository reservaRepository;

    // NUEVO: Inyectamos el servicio para usar la lógica de los puntos
    @Autowired
    private ReservaService reservaService;

    // 1. OBTENER RESERVAS POR RANGO DE FECHAS
    @GetMapping("/reservas-rango")
    public ResponseEntity<List<Reserva>> getReservasPorRango(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {

        LocalDateTime inicio = desde.atStartOfDay();
        LocalDateTime fin = hasta.atTime(23, 59, 59);

        List<Reserva> reservas = reservaRepository.findByFechaTurnoInicioBetweenOrderByFechaTurnoInicioAsc(inicio, fin);
        return ResponseEntity.ok(reservas);
    }

    // 2. CANCELAR RESERVA
    @PutMapping("/reservas/{id}/cancelar")
    public ResponseEntity<?> cancelarReserva(@PathVariable Long id) {
        return reservaRepository.findById(id).map(reserva -> {
            reserva.setEstado(EstadoReserva.CANCELADA);
            reservaRepository.save(reserva);
            return ResponseEntity.ok("Reserva cancelada con éxito");
        }).orElse(ResponseEntity.notFound().build());
    }

    // 3. CONFIRMAR RESERVA (CORREGIDO PARA USAR EL SERVICE Y SUMAR PUNTOS)
    @PutMapping("/reservas/{id}/confirmar")
    public ResponseEntity<?> confirmarReservaManual(@PathVariable Long id) {
        try {
            // Llamamos a la función del servicio que cambia el estado, suma puntos y da sellos
            Reserva reservaConfirmada = reservaService.confirmarReserva(id);
            return ResponseEntity.ok(reservaConfirmada);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }
}