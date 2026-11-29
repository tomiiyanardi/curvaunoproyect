package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.dtos.ReservaRequest;
import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.enums.Rol;
import com.curvauno.curvaunoproyect.services.ReservaService;
import com.curvauno.curvaunoproyect.services.ReservaServiceImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping(path = "api/reservas")
public class ReservaController extends BaseControllerImpl<Reserva, ReservaServiceImpl> {

    private static final Logger log = LoggerFactory.getLogger(ReservaController.class);

    @Autowired
    private ReservaService reservaService;

    // --- MÉTODO CREAR ---
    @PostMapping("/crear")
    public ResponseEntity<?> crear(@RequestBody ReservaRequest request, @AuthenticationPrincipal Usuario usuario) {
        if (request.getUsuario() == null || !usuario.getId().equals(request.getUsuario().getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        log.info(">>> Solicitud recibida en POST /api/reservas/crear para usuario ID: {}",
                (request.getUsuario() != null ? request.getUsuario().getId() : "null"));
        try {
            Reserva reservaGuardada = reservaService.crearReservaDesdeRequest(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(reservaGuardada);
        } catch (Exception e) {
            log.error("Error en POST /api/reservas/crear: ", e);
            return ResponseEntity.badRequest().body(Map.of("error",
                    e.getMessage() == null ? "No se pudo crear la reserva." : e.getMessage()));
        }
    }

    @GetMapping("/mis-reservas")
    public ResponseEntity<?> misReservas(@RequestHeader("Authorization") String token) {
        return ResponseEntity.badRequest().body("Falta implementar extracción de ID desde Token");
    }

    @GetMapping("/usuario/{id}")
    public ResponseEntity<List<Reserva>> getReservasUsuario(@PathVariable Long id, @AuthenticationPrincipal Usuario usuario) {
        if (!id.equals(usuario.getId()) && usuario.getRol() != Rol.ADMIN) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(reservaService.obtenerReservasPorUsuario(id));
    }

    // --- MÉTODO REPROGRAMAR ---
    @PutMapping("/{id}/reprogramar")
    public ResponseEntity<?> reprogramar(@PathVariable Long id, @RequestBody Map<String, Object> payload,
                                         @AuthenticationPrincipal Usuario usuario) {
        try {
            Reserva reservaActual = reservaService.findById(id);
            if (reservaActual == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Reserva no encontrada");
            }

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            boolean esAdmin = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ADMIN") || a.getAuthority().equals("ROLE_ADMIN"));
            if (!esAdmin && !usuario.getId().equals(reservaActual.getUsuario().getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            if (!esAdmin && reservaActual.isReprogramada()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body("Ya has utilizado tu único cambio de fecha permitido. Contacta al administrador.");
            }

            LocalDateTime nuevaFecha = LocalDateTime.parse(payload.get("nuevaFecha").toString());
            List<Integer> idsRaw = (List<Integer>) payload.get("nuevasButacasIds");
            List<Long> nuevasButacasIds = idsRaw.stream().map(Integer::longValue).toList();

            Reserva actualizada = reservaService.reprogramarReserva(id, usuario.getId(), nuevaFecha, nuevasButacasIds);

            return ResponseEntity.ok(actualizada);

        } catch (Exception e) {
            log.error("Error en PUT /api/reservas/{}/reprogramar: ", id, e);
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
