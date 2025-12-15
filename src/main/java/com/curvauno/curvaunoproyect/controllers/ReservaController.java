package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.dtos.ReservaRequest;
import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.services.MercadoPagoService;
import com.curvauno.curvaunoproyect.services.ReservaService;
import com.curvauno.curvaunoproyect.services.ReservaServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

    // --- CORRECCIÓN AQUÍ ---
    // Cambiamos la ruta a "/crear" para evitar el conflicto "Ambiguous mapping"
    // con el método save() del BaseControllerImpl
    @PostMapping("/crear")
    public ResponseEntity<?> crear(@RequestBody ReservaRequest request) {
        try {
            // 1. Llamamos al servicio que traduce DTO -> Entidad
            Reserva reservaGuardada = servicio.crearReservaDesdeRequest(request);

            // 2. Generamos el link de pago
            String linkPago = mercadoPagoService.crearPreferencia(reservaGuardada);

            // 3. Devolvemos la reserva con el link
            reservaGuardada.setUrlPago(linkPago);

            return ResponseEntity.status(HttpStatus.CREATED).body(reservaGuardada);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
    @GetMapping("/mis-reservas")
    public ResponseEntity<?> misReservas(@RequestHeader("Authorization") String token) {
        // Aquí deberías extraer el ID del usuario del Token o pasarlo como param si no tienes seguridad completa aún.
        // Para simplificar según tu código actual donde extraes el usuario en el front:
        // (Lo ideal es sacar el ID del token JWT, pero usaremos un param por ahora para que te funcione rápido)
        return ResponseEntity.badRequest().body("Falta implementar extracción de ID desde Token");
    }

    // USAR ESTE SI LE MANDAS EL ID POR PARAMETRO (Más fácil para tu etapa actual)
    @GetMapping("/usuario/{id}")
    public ResponseEntity<List<Reserva>> getReservasUsuario(@PathVariable Long id) {
        return ResponseEntity.ok(reservaService.obtenerReservasPorUsuario(id));
    }

    @PutMapping("/{id}/reprogramar")
    public ResponseEntity<?> reprogramar(@PathVariable Long id, @RequestBody Map<String, Object> payload) { // <--- Object para permitir listas
        try {
            Long idUsuario = Long.parseLong(payload.get("idUsuario").toString());
            LocalDateTime nuevaFecha = LocalDateTime.parse(payload.get("nuevaFecha").toString());

            // Extraer lista de IDs
            List<Integer> idsRaw = (List<Integer>) payload.get("nuevasButacasIds");
            List<Long> nuevasButacasIds = idsRaw.stream().map(Integer::longValue).toList();

            Reserva actualizada = reservaService.reprogramarReserva(id, idUsuario, nuevaFecha, nuevasButacasIds);
            return ResponseEntity.ok(actualizada);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}