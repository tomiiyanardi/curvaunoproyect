package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.services.MercadoPagoService;
import com.curvauno.curvaunoproyect.services.ReservaServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin(origins = "*") // Permite peticiones desde cualquier lado (útil para frontend)
@RequestMapping(path = "api/reservas")
public class ReservaController extends BaseControllerImpl<Reserva, ReservaServiceImpl> {
    @Autowired
    private MercadoPagoService mercadoPagoService; // Inyectamos el servicio de cobro

    @Override
    @PostMapping("") // Sobreescribimos el método POST original
    public ResponseEntity<?> save(@RequestBody Reserva reserva) {
        try {
            // 1. Guardamos la reserva (Aquí se ejecutan las validaciones de horario/blindaje)
            Reserva reservaGuardada = servicio.save(reserva);

            // 2. Generamos el link de pago con el ID real que acabamos de crear
            String linkPago = mercadoPagoService.crearPreferencia(reservaGuardada);

            // 3. Metemos el link en el objeto para devolverlo
            reservaGuardada.setUrlPago(linkPago);

            // (Opcional) Si quieres guardar el ID de preferencia en la DB, podrías hacer un update aquí,
            // pero con devolver el link ya funciona para el front.

            return ResponseEntity.status(HttpStatus.CREATED).body(reservaGuardada);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
}
