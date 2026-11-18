package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Reserva;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Autowired
    private JavaMailSender mailSender;

    // Lee el correo de envío desde application.properties o variable de entorno
    @Value("${spring.mail.username:}")
    private String remitente;

    // Correo donde quieres RECIBIR las notificaciones
    @Value("${admin.email:}")
    private String correoAdmin;

    public String getCorreoAdmin() {
        return correoAdmin;
    }

    public String getRemitente() {
        return remitente;
    }

    /**
     * Envío seguro de email usando datos planos (evita LazyInitializationException al ejecutarse en hilos asíncronos).
     */
    public void notificarNuevaReservaAdmin(String nombrePiloto, String emailPiloto, String fechaTurno, String simuladores, BigDecimal montoSenia) {
        try {
            if (correoAdmin == null || correoAdmin.trim().isEmpty()) {
                log.error("No se pudo enviar el correo: la propiedad admin.email (ADMIN_EMAIL) no está configurada en las variables de entorno.");
                return;
            }

            if (remitente == null || remitente.trim().isEmpty()) {
                log.error("No se pudo enviar el correo: la propiedad spring.mail.username (MAIL_USERNAME) no está configurada en las variables de entorno.");
                return;
            }

            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(remitente.trim());
            mensaje.setTo(correoAdmin.trim());
            mensaje.setSubject("NUEVA RESERVA - CurvaUno Sim Racing");

            String texto = "¡Hola Admin!\n\n" +
                    "Acaba de ingresar una nueva reserva en el sistema.\n\n" +
                    "Piloto: " + nombrePiloto + "\n" +
                    "Email: " + emailPiloto + "\n" +
                    "Turno: " + fechaTurno + " hs\n" +
                    "Simuladores: " + simuladores + "\n" +
                    "Total a Señar: $" + montoSenia + "\n\n" +
                    "Revisa tu WhatsApp, deberías recibir el comprobante pronto.\n" +
                    "Ingresa al panel para aprobarla.";

            mensaje.setText(texto);
            log.info("Enviando correo de aviso de nueva reserva a {} desde {}...", correoAdmin.trim(), remitente.trim());
            mailSender.send(mensaje);
            log.info("¡Correo de aviso de nueva reserva enviado exitosamente al Admin ({})!", correoAdmin.trim());

        } catch (Exception e) {
            log.error("ERROR crítico enviando email de notificación al Admin: {}", e.getMessage(), e);
        }
    }

    /**
     * Sobrecarga para mantener compatibilidad pasando la entidad Reserva.
     */
    public void notificarNuevaReservaAdmin(Reserva reserva) {
        if (reserva == null) return;

        String nombrePiloto = (reserva.getUsuario() != null && reserva.getUsuario().getNombre() != null)
                ? reserva.getUsuario().getNombre() : "Usuario";
        String emailPiloto = (reserva.getUsuario() != null && reserva.getUsuario().getEmail() != null)
                ? reserva.getUsuario().getEmail() : "";
        String fecha = (reserva.getFechaTurnoInicio() != null)
                ? reserva.getFechaTurnoInicio().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) : "";

        String butacas = "";
        try {
            if (reserva.getDetalles() != null) {
                butacas = reserva.getDetalles().stream()
                        .filter(d -> d.getButaca() != null && d.getButaca().getNombre() != null)
                        .map(d -> d.getButaca().getNombre())
                        .collect(Collectors.joining(", "));
            }
        } catch (Exception e) {
            log.warn("No se pudieron extraer detalles de butacas de la entidad: {}", e.getMessage());
        }

        BigDecimal montoSenia = reserva.getMontoSeniaPactado() != null ? reserva.getMontoSeniaPactado() : BigDecimal.ZERO;

        notificarNuevaReservaAdmin(nombrePiloto, emailPiloto, fecha, butacas, montoSenia);
    }

    /**
     * Método de prueba para diagnosticar si las credenciales SMTP de Gmail funcionan.
     */
    public void enviarEmailPrueba() {
        if (correoAdmin == null || correoAdmin.trim().isEmpty()) {
            throw new IllegalStateException("La variable ADMIN_EMAIL (admin.email) está vacía o no configurada.");
        }
        if (remitente == null || remitente.trim().isEmpty()) {
            throw new IllegalStateException("La variable MAIL_USERNAME (spring.mail.username) está vacía o no configurada.");
        }

        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente.trim());
        mensaje.setTo(correoAdmin.trim());
        mensaje.setSubject("PRUEBA DE CONEXIÓN - CurvaUno Sim Racing");
        mensaje.setText("¡Hola!\n\nEste es un correo de prueba enviado desde el backend de CurvaUno para verificar que la configuración de Gmail SMTP y las credenciales funcionan perfectamente.");

        log.info("Enviando correo de prueba a {} desde {}...", correoAdmin.trim(), remitente.trim());
        mailSender.send(mensaje);
        log.info("¡Correo de prueba enviado exitosamente a {}!", correoAdmin.trim());
    }
}
