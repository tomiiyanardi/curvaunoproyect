package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Pago;
import com.curvauno.curvaunoproyect.services.PagoServiceImpl;
import org.springframework.beans.factory.annotation.Value; // <--- IMPORTANTE
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping(path = "api/pagos")
public class PagoController extends BaseControllerImpl<Pago, PagoServiceImpl> {

    // Leemos la URL de tu Frontend desde las variables de entorno
    // Si no existe, usa localhost por defecto (útil para cuando programes en tu PC)
    @Value("${mp.redirect.url}")
    private String frontendUrl;

    // --- PUENTE DE REDIRECCIÓN ---
    // Mercado Pago -> Backend (Railway) -> Frontend (Vercel)
    @GetMapping("/success")
    public void paymentSuccess(HttpServletResponse response) throws IOException {
        System.out.println("DEBUG: Redirigiendo al Frontend: " + frontendUrl);

        // Redirigimos a la URL de Vercel con el parámetro de éxito
        response.sendRedirect(frontendUrl + "/?collection_status=approved");
    }

    // --- WEBHOOK (Notificaciones invisibles de MP) ---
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
                // Procesamos el pago en segundo plano
                servicio.procesarNotificacion(id, topic);
            }

            return ResponseEntity.ok().build();

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.getMessage());
        }
    }
}