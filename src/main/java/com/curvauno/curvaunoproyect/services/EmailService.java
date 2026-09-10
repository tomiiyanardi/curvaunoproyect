package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Reserva;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    // Lee el correo de envío desde tu properties
    @Value("${spring.mail.username}")
    private String remitente;

    // Correo donde quieres RECIBIR las notificaciones
    @Value("${admin.email}")
    private String correoAdmin;

    public void notificarNuevaReservaAdmin(Reserva reserva) {
        try {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(remitente);
            mensaje.setTo(correoAdmin);
            mensaje.setSubject("NUEVA RESERVA - CurvaUno Sim Racing");

            String butacas = reserva.getDetalles().stream()
                    .map(d -> d.getButaca().getNombre())
                    .collect(Collectors.joining(", "));

            String fecha = reserva.getFechaTurnoInicio().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));

            String texto = "¡Hola Admin!\n\n" +
                    "Acaba de ingresar una nueva reserva en el sistema.\n\n" +
                    "Piloto: " + reserva.getUsuario().getNombre() + "\n" +
                    "Email: " + reserva.getUsuario().getEmail() + "\n" +
                    "Turno: " + fecha + " hs\n" +
                    "Simuladores: " + butacas + "\n" +
                    "Total a Señar: $" + reserva.getMontoSeniaPactado() + "\n\n" +
                    "Revisa tu WhatsApp, deberías recibir el comprobante pronto.\n" +
                    "Ingresa al panel para aprobarla.";

            mensaje.setText(texto);
            mailSender.send(mensaje);

            System.out.println("Email de alerta enviado al Admin.");

        } catch (Exception e) {
            System.err.println("Error enviando email: " + e.getMessage());
        }
    }
}