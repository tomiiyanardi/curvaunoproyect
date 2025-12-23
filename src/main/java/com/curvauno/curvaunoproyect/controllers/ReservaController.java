package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.dtos.ReservaRequest;
import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.services.MercadoPagoService;
import com.curvauno.curvaunoproyect.services.ReservaService;
import com.curvauno.curvaunoproyect.services.ReservaServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication; // Import necesario
import org.springframework.security.core.context.SecurityContextHolder; // Import necesario
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping(path = "api/reservas")
public class ReservaController extends BaseControllerImpl<Reserva, ReservaServiceImpl> {

    @Autowired
    private MercadoPagoService mercadoPagoService;

    @Autowired
    private ReservaService reservaService;

    // --- MÉTODO CREAR (INTACTO, solo corrección de variable 'servicio' a 'reservaService' para evitar error) ---
    @PostMapping("/crear")
    public ResponseEntity<?> crear(@RequestBody ReservaRequest request) {
        try {
            // Usamos reservaService explícito para asegurar que encuentre el método específico
            Reserva reservaGuardada = reservaService.crearReservaDesdeRequest(request);

            String linkPago = mercadoPagoService.crearPreferencia(reservaGuardada);
            reservaGuardada.setUrlPago(linkPago);

            return ResponseEntity.status(HttpStatus.CREATED).body(reservaGuardada);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    @GetMapping("/mis-reservas")
    public ResponseEntity<?> misReservas(@RequestHeader("Authorization") String token) {
        return ResponseEntity.badRequest().body("Falta implementar extracción de ID desde Token");
    }

    @GetMapping("/usuario/{id}")
    public ResponseEntity<List<Reserva>> getReservasUsuario(@PathVariable Long id) {
        return ResponseEntity.ok(reservaService.obtenerReservasPorUsuario(id));
    }

    // --- MÉTODO REPROGRAMAR (MODIFICADO CON EL REQUISITO) ---
    @PutMapping("/{id}/reprogramar")
    public ResponseEntity<?> reprogramar(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        try {
            // 1. Buscamos la reserva para chequear su estado actual
            Reserva reservaActual = reservaService.findById(id);
            if (reservaActual == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Reserva no encontrada");
            }

            // 2. Detectar quién es el usuario (Admin o Piloto)
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            boolean esAdmin = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ADMIN") || a.getAuthority().equals("ROLE_ADMIN"));

            // 3. VALIDACIÓN: Si NO es admin y la reserva YA fue reprogramada -> Error
            if (!esAdmin && reservaActual.isReprogramada()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body("Ya has utilizado tu único cambio de fecha permitido. Contacta al administrador.");
            }

            // 4. Lógica original de parsing de datos
            Long idUsuario = Long.parseLong(payload.get("idUsuario").toString());
            LocalDateTime nuevaFecha = LocalDateTime.parse(payload.get("nuevaFecha").toString());
            List<Integer> idsRaw = (List<Integer>) payload.get("nuevasButacasIds");
            List<Long> nuevasButacasIds = idsRaw.stream().map(Integer::longValue).toList();

            // 5. Ejecutar reprogramación
            Reserva actualizada = reservaService.reprogramarReserva(id, idUsuario, nuevaFecha, nuevasButacasIds);

            // 6. ACTUALIZAR BANDERA: Si fue el usuario quien lo hizo, "quemamos" su oportunidad.
            if (!esAdmin) {
                actualizada.setReprogramada(true);
                // Guardamos el cambio de estado usando el servicio heredado o el específico
                reservaService.update(actualizada.getId(), actualizada);
            }

            return ResponseEntity.ok(actualizada);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}