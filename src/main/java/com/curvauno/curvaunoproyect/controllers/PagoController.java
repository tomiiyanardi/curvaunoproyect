package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Pago;
import com.curvauno.curvaunoproyect.services.PagoServiceImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping(path = "api/pagos")
public class PagoController extends BaseControllerImpl<Pago, PagoServiceImpl> {

    // Escucha lo que MP nos avisa
    @PostMapping("/webhook")
    public ResponseEntity<?> receiveWebhook(@RequestParam Map<String, String> queryParams) {
        try {
            System.out.println("Webhook recibido: " + queryParams);

            String id = queryParams.get("data.id");
            if (id == null) {
                id = queryParams.get("id");
            }

            String topic = queryParams.get("type");
            if (topic == null) {
                topic = queryParams.get("topic");
            }

            if (id != null && topic != null) {
                servicio.procesarNotificacion(id, topic);
            }

            return ResponseEntity.ok().build();

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.getMessage());
        }
    }
}