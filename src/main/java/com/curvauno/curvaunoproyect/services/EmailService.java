package com.curvauno.curvaunoproyect.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final ResendEmailService resend;
    private final String remitenteSmtp;
    private final String claveSmtp;
    private final String correoAdmin;

    public EmailService(JavaMailSender mailSender, ResendEmailService resend,
            @Value("${spring.mail.username:}") String remitenteSmtp,
            @Value("${spring.mail.password:}") String claveSmtp,
            @Value("${admin.email:}") String correoAdmin) {
        this.mailSender = mailSender;
        this.resend = resend;
        this.remitenteSmtp = remitenteSmtp.trim();
        this.claveSmtp = claveSmtp;
        this.correoAdmin = correoAdmin.trim();
    }

    public String getCorreoAdmin() {
        return correoAdmin;
    }

    public boolean usaResend() {
        return resend.habilitado();
    }

    public boolean tieneSmtpConfigurado() {
        return !remitenteSmtp.isEmpty() && !claveSmtp.isBlank();
    }

    public void enviarAlAdmin(String asunto, String texto, String claveEnvio) {
        if (correoAdmin.isEmpty()) {
            throw new IllegalStateException("Configurá ADMIN_EMAIL con el correo que recibe los avisos.");
        }
        if (usaResend()) {
            resend.enviar(correoAdmin, asunto, texto, claveEnvio);
            return;
        }
        if (!tieneSmtpConfigurado()) {
            throw new IllegalStateException("Configurá RESEND_API_KEY o las credenciales SMTP MAIL_USERNAME y MAIL_PASSWORD.");
        }

        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitenteSmtp);
        mensaje.setTo(correoAdmin);
        mensaje.setSubject(asunto);
        mensaje.setText(texto);
        mailSender.send(mensaje);
    }

    public void enviarAlPiloto(String destinatario, String asunto, String texto, String claveEnvio) {
        resend.enviar(destinatario.trim(), asunto, texto, claveEnvio);
    }

    public void enviarEmailPrueba() {
        enviarAlAdmin("Prueba de avisos de reserva | Curva Uno",
                "Llegó el correo de prueba de las notificaciones de reserva de Curva Uno Sim Racing.",
                "prueba-admin/" + UUID.randomUUID());
    }
}
