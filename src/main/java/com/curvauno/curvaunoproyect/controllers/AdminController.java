package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.entities.Canje;
import com.curvauno.curvaunoproyect.repositories.ReservaRepository;
import com.curvauno.curvaunoproyect.services.EmailService;
import com.curvauno.curvaunoproyect.services.ReservaService;
import com.curvauno.curvaunoproyect.services.MercadoService;
import com.curvauno.curvaunoproyect.services.WhatsAppReservaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    @Autowired
    private ReservaRepository reservaRepository;

    // NUEVO: Inyectamos el servicio para usar la lógica de los puntos
    @Autowired
    private ReservaService reservaService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private WhatsAppReservaService whatsAppReservaService;

    @Autowired
    private MercadoService mercadoService;

    // 1. OBTENER RESERVAS POR RANGO DE FECHAS
    @GetMapping("/reservas-rango")
    public ResponseEntity<List<Reserva>> getReservasPorRango(
            @RequestParam("desde") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("hasta") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {

        LocalDateTime inicio = desde.atStartOfDay();
        LocalDateTime fin = hasta.atTime(23, 59, 59);

        List<Reserva> reservas = reservaRepository.findByFechaTurnoInicioBetweenOrderByFechaTurnoInicioAsc(inicio, fin);
        var canjesPorReserva = mercadoService.paraReservas(reservas.stream().map(Reserva::getId).toList())
                .stream().collect(Collectors.groupingBy(Canje::getReservaId));
        reservas.forEach(reserva -> reserva.setCanjes(canjesPorReserva.getOrDefault(reserva.getId(), List.of())));
        return ResponseEntity.ok(reservas);
    }

    // 2. CANCELAR RESERVA
    @PutMapping("/reservas/{id}/cancelar")
    public ResponseEntity<?> cancelarReserva(@PathVariable Long id) {
        try {
            reservaService.cancelarReserva(id);
            return ResponseEntity.ok("Reserva cancelada con éxito");
        } catch (java.util.NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        }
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

    // 4. TEST DE CONEXIÓN DE EMAIL
    @RequestMapping(value = "/test-email", method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<?> testEmail() {
        try {
            emailService.enviarEmailPrueba();
            String proveedor = emailService.usaResend() ? "Resend" : "Gmail";
            return ResponseEntity.ok(Map.of(
                    "status", "OK",
                    "mensaje", proveedor + " aceptó el correo de prueba para " + emailService.getCorreoAdmin()
                            + ". Verificá la bandeja de entrada."
            ));
        } catch (IllegalStateException e) {
            return errorPruebaAviso("CONFIGURACION", e.getMessage());
        } catch (RestClientResponseException e) {
            return errorPruebaAviso("RESPUESTA_RESEND", "Resend rechazó el correo (HTTP "
                    + e.getStatusCode().value() + "). Revisá la API key, el dominio del remitente y la actividad en Resend.");
        } catch (RestClientException e) {
            return errorPruebaAviso("CONEXION_RESEND", "No se pudo completar la solicitud a Resend.");
        } catch (MailAuthenticationException e) {
            log.warn("Gmail rechazó la autenticación SMTP de la prueba de correo.", e);
            return errorPruebaAviso("AUTENTICACION_SMTP",
                    "Gmail rechazó el inicio de sesión SMTP. Revisá MAIL_USERNAME y la contraseña de aplicación en MAIL_PASSWORD.");
        } catch (MailException e) {
            log.warn("Falló la prueba de correo SMTP.", e);
            if (e.contains(SocketTimeoutException.class) || e.contains(ConnectException.class)
                    || e.contains(UnknownHostException.class)) {
                return errorPruebaAviso("CONEXION_SMTP",
                        "No se pudo conectar a smtp.gmail.com:587. Revisá la salida SMTP del hosting.");
            }
            return errorPruebaAviso("ENVIO_SMTP", "Falló el envío. Revisá el detalle en los logs del backend.");
        }
    }

    @PostMapping("/test-whatsapp")
    public ResponseEntity<?> testWhatsapp() {
        try {
            whatsAppReservaService.enviarPrueba();
            return ResponseEntity.ok(Map.of("status", "OK",
                    "mensaje", "Meta aceptó el mensaje de prueba. Verificá que llegue al WhatsApp configurado."));
        } catch (IllegalStateException e) {
            return errorPruebaAviso("CONFIGURACION", e.getMessage());
        } catch (RestClientResponseException e) {
            return errorPruebaAviso("RESPUESTA_META", "Meta rechazó el mensaje (HTTP "
                    + e.getStatusCode().value() + "). Revisá el token, el número de prueba y la plantilla hello_world.");
        } catch (RestClientException e) {
            return errorPruebaAviso("CONEXION_META", "No se pudo completar la solicitud a Meta.");
        }
    }

    private ResponseEntity<Map<String, String>> errorPruebaAviso(String codigo, String mensaje) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("status", "ERROR", "codigo", codigo, "mensaje", mensaje));
    }
}
