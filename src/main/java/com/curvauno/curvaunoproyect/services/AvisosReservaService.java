package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import com.curvauno.curvaunoproyect.enums.Rol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
public class AvisosReservaService {

    private static final Logger log = LoggerFactory.getLogger(AvisosReservaService.class);
    private static final DateTimeFormatter FORMATO_TURNO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final EmailService correo;
    private final WhatsAppReservaService whatsapp;

    public AvisosReservaService(EmailService correo, WhatsAppReservaService whatsapp) {
        this.correo = correo;
        this.whatsapp = whatsapp;
    }

    public void nuevaReserva(Reserva reserva, int canjesVinculados) {
        Long id = reserva.getId();

        if (correo.usaResend() || (!whatsapp.avisosActivos() && correo.tieneSmtpConfigurado())) {
            String texto = "Ingresó una reserva pendiente de seña."
                    + "\n\n" + importes(reserva, false)
                    + (canjesVinculados > 0 ? "\nCanjes para entregar: " + canjesVinculados : "");
            avisarAlAdmin(reserva, "nueva", "Nueva reserva", texto);
        }
        if (whatsapp.avisosActivos()) {
            String turno = turnoFormateado(reserva);
            despuesDeGuardar(id, "WhatsApp al administrador", () -> whatsapp.notificarNuevaReserva(id, turno));
        }
        if (correo.usaResend()) {
            avisarAlPiloto(reserva, "pendiente", "Reserva recibida",
                    "Recibimos tu reserva. Seguí las instrucciones del sitio para enviar el comprobante de seña. "
                            + "Te avisaremos por correo cuando la revisemos.\n\n" + importes(reserva, false));
        }
    }

    public void reservaConfirmada(Reserva reserva) {
        if (!correo.usaResend() || reserva.getUsuario().getRol() == Rol.ADMIN) {
            return;
        }
        String importes = importes(reserva, true);
        avisarAlAdmin(reserva, "confirmada", "Seña confirmada · Reserva",
                "Se aprobó la seña de la reserva.\n\n" + importes);
        avisarAlPiloto(reserva, "confirmada", "Reserva confirmada",
                "Aprobamos tu seña y tu reserva está confirmada. ¡Te esperamos en Curva Uno!\n\n" + importes);
    }

    public void reservaCancelada(Reserva reserva, EstadoReserva estadoAnterior) {
        String detalle = estadoAnterior == EstadoReserva.PENDIENTE_PAGO
                ? "Tu reserva fue cancelada antes de que se confirmara la seña."
                : "Tu reserva fue cancelada.";
        avisarAlPiloto(reserva, "cancelada", "Reserva cancelada", detalle);
    }

    private void avisarAlAdmin(Reserva reserva, String evento, String titulo, String detalle) {
        Long id = reserva.getId();
        String asunto = titulo + " #" + id + " | Curva Uno";
        String texto = "Piloto: " + reserva.getUsuario().getNombre()
                + "\nCorreo: " + reserva.getUsuario().getEmail() + "\n" + resumen(reserva)
                + "\n\n" + detalle
                + "\n\nConsultá la reserva en https://www.curvauno.ar/admin";
        despuesDeGuardar(id, "correo al administrador",
                () -> correo.enviarAlAdmin(asunto, texto, "reserva/" + id + "/" + evento + "/admin"));
    }

    private void avisarAlPiloto(Reserva reserva, String evento, String titulo, String detalle) {
        String destinatario = reserva.getUsuario().getEmail();
        if (!correo.usaResend() || reserva.getUsuario().getRol() == Rol.ADMIN
                || destinatario == null || destinatario.isBlank()) {
            return;
        }

        Long id = reserva.getId();
        String asunto = titulo + " #" + id + " | Curva Uno";
        String texto = resumen(reserva) + "\n\n" + detalle
                + "\n\nPodés consultar tus reservas en https://www.curvauno.ar/perfil\n"
                + "\nCurva Uno Sim Racing";
        despuesDeGuardar(id, "correo al piloto", () ->
                correo.enviarAlPiloto(destinatario, asunto, texto, "reserva/" + id + "/" + evento + "/piloto"));
    }

    private static String resumen(Reserva reserva) {
        String butacas = reserva.getDetalles().stream()
                .filter(detalle -> detalle.getButaca() != null && detalle.getButaca().getNombre() != null)
                .map(detalle -> detalle.getButaca().getNombre())
                .collect(Collectors.joining(", "));
        Integer duracion = reserva.getDuracionHoras();
        return "Turno: " + turnoFormateado(reserva)
                + (duracion == null ? "" : "\nDuración: " + duracion + (duracion == 1 ? " hora" : " horas"))
                + (butacas.isEmpty() ? "" : "\nButacas: " + butacas);
    }

    private static String turnoFormateado(Reserva reserva) {
        return reserva.getFechaTurnoInicio() == null ? "Sin fecha registrada"
                : reserva.getFechaTurnoInicio().format(FORMATO_TURNO);
    }

    private static String importes(Reserva reserva, boolean seniaConfirmada) {
        BigDecimal total = reserva.getPrecioTotalPactado();
        BigDecimal senia = reserva.getMontoSeniaPactado();
        NumberFormat moneda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));
        String totalTexto = total == null ? "Sin importe registrado" : moneda.format(total);
        String seniaTexto = senia == null ? "Sin importe registrado" : moneda.format(senia);
        String texto = "Total de la reserva: " + totalTexto
                + (seniaConfirmada ? "\nSeña confirmada: " : "\nSeña pendiente: ") + seniaTexto;
        if (total != null && senia != null) {
            BigDecimal saldo = total.subtract(senia).max(BigDecimal.ZERO);
            String etiqueta = seniaConfirmada ? "Saldo a pagar en el local" : "Saldo en el local una vez aprobada la seña";
            texto += "\n" + etiqueta + ": " + moneda.format(saldo);
        }
        return texto;
    }

    private void despuesDeGuardar(Long id, String canal, Runnable enviar) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                CompletableFuture.runAsync(() -> {
                    try {
                        enviar.run();
                        log.info("Proveedor aceptó el aviso por {} de la reserva {}.", canal, id);
                    } catch (RestClientResponseException e) {
                        log.warn("Proveedor rechazó el aviso por {} de la reserva {} (HTTP {}).",
                                canal, id, e.getStatusCode().value());
                    } catch (RuntimeException e) {
                        log.warn("Falló el aviso por {} de la reserva {} ({}).", canal, id, e.getClass().getSimpleName());
                    }
                });
            }
        });
    }
}
