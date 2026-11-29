package com.curvauno.curvaunoproyect;

import com.curvauno.curvaunoproyect.entities.Butaca;
import com.curvauno.curvaunoproyect.entities.DetalleReserva;
import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import com.curvauno.curvaunoproyect.services.AvisosReservaService;
import com.curvauno.curvaunoproyect.services.EmailService;
import com.curvauno.curvaunoproyect.services.ResendEmailService;
import com.curvauno.curvaunoproyect.services.WhatsAppReservaService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class AvisosReservaTests {

    private record Solicitud(String url, String token, String claveEnvio, JsonNode datos) {}
    private final LinkedBlockingQueue<Solicitud> solicitudesCorreo = new LinkedBlockingQueue<>();
    private final LinkedBlockingQueue<Solicitud> solicitudesWhatsApp = new LinkedBlockingQueue<>();
    private final JavaMailSender smtp = mock(JavaMailSender.class);
    private final ResendEmailService resend = new ResendEmailService(simulador(solicitudesCorreo, HttpStatus.OK),
            "clave-prueba", "Curva Uno <reservas@example.com>");
    private final EmailService correo = new EmailService(smtp, resend, "smtp@example.com", "prueba", "admin@example.com");

    @Test
    void avisaPorAmbosCanalesDespuesDelCommitAunqueMetaRechaceElEnvio() throws Exception {
        WhatsAppReservaService whatsapp = new WhatsAppReservaService(simulador(solicitudesWhatsApp, HttpStatus.BAD_REQUEST),
                "v27.0", "123", "token-prueba", "+5491100000000", true);
        AvisosReservaService avisos = new AvisosReservaService(correo, whatsapp);
        Reserva reserva = new Reserva();
        reserva.setId(42L);
        reserva.setFechaTurnoInicio(LocalDateTime.of(2026, 12, 2, 19, 0));
        reserva.setDuracionHoras(2);
        reserva.setDetalles(List.of(detalle("Moza 1"), detalle("Moza 2")));
        reserva.setPrecioTotalPactado(new BigDecimal("45900"));
        reserva.setMontoSeniaPactado(new BigDecimal("10000"));
        Usuario piloto = new Usuario();
        piloto.setNombre("Piloto de prueba");
        piloto.setEmail("piloto@example.com");
        reserva.setUsuario(piloto);

        confirmarTransaccion(() -> avisos.nuevaReserva(reserva, 1));
        Solicitud whatsappAdmin = solicitudesWhatsApp.poll(5, TimeUnit.SECONDS);
        assertThat(whatsappAdmin).isNotNull();
        assertThat(whatsappAdmin.url()).isEqualTo("https://graph.facebook.com/v27.0/123/messages");
        assertThat(whatsappAdmin.datos().path("template").path("name").asText()).isEqualTo("nueva_reserva_admin");
        assertThat(whatsappAdmin.datos().path("to").asText()).isEqualTo("5491100000000");
        assertThat(whatsappAdmin.datos().at("/template/components/0/parameters/1/text").asText()).isEqualTo("02/12/2026 19:00");

        Solicitud primerCorreo = solicitudesCorreo.poll(5, TimeUnit.SECONDS);
        Solicitud segundoCorreo = solicitudesCorreo.poll(5, TimeUnit.SECONDS);
        assertThat(new Solicitud[] {primerCorreo, segundoCorreo}).doesNotContainNull();
        assertThat(new Solicitud[] {primerCorreo, segundoCorreo}).extracting(Solicitud::claveEnvio)
                .containsExactlyInAnyOrder("reserva/42/nueva/admin", "reserva/42/pendiente/piloto");
        assertThat(new Solicitud[] {primerCorreo, segundoCorreo})
                .extracting(solicitud -> solicitud.datos().at("/to/0").asText())
                .containsExactlyInAnyOrder("admin@example.com", "piloto@example.com");
        Solicitud nuevaAdmin = "reserva/42/nueva/admin".equals(primerCorreo.claveEnvio()) ? primerCorreo : segundoCorreo;
        assertThat(nuevaAdmin.datos().path("text").asText())
                .contains("Correo: piloto@example.com", "Turno: 02/12/2026 19:00", "Duración: 2 horas",
                        "Butacas: Moza 1, Moza 2", "Total de la reserva:", "45.900,00",
                        "Seña pendiente:", "10.000,00", "Saldo en el local una vez aprobada la seña", "35.900,00",
                        "Canjes para entregar: 1")
                .doesNotContain("Seña confirmada:");
        assertThat(primerCorreo.url()).isEqualTo("https://api.resend.com/emails");
        assertThat(primerCorreo.token()).isEqualTo("Bearer clave-prueba");

        confirmarTransaccion(() -> avisos.reservaConfirmada(reserva));
        Solicitud[] confirmaciones = {solicitudesCorreo.poll(5, TimeUnit.SECONDS), solicitudesCorreo.poll(5, TimeUnit.SECONDS)};
        assertThat(confirmaciones).doesNotContainNull().extracting(Solicitud::claveEnvio)
                .containsExactlyInAnyOrder("reserva/42/confirmada/admin", "reserva/42/confirmada/piloto");
        assertThat(confirmaciones).allSatisfy(confirmacion -> assertThat(confirmacion.datos().path("text").asText())
                .contains("Butacas: Moza 1, Moza 2", "Seña confirmada:", "10.000,00", "Saldo a pagar en el local:", "35.900,00")
                .doesNotContain("Seña pendiente:"));
        confirmarTransaccion(() -> avisos.reservaCancelada(reserva, EstadoReserva.CONFIRMADA_SENA));
        assertThat(solicitudesCorreo.poll(5, TimeUnit.SECONDS)).isNotNull()
                .extracting(Solicitud::claveEnvio).isEqualTo("reserva/42/cancelada/piloto");
        verifyNoInteractions(smtp);
    }

    private static DetalleReserva detalle(String nombre) {
        Butaca butaca = new Butaca();
        butaca.setNombre(nombre);
        DetalleReserva detalle = new DetalleReserva();
        detalle.setButaca(butaca);
        return detalle;
    }

    @Test
    void enviaPruebasAlAdminSinHabilitarElAvisoAutomaticoDeWhatsApp() throws Exception {
        WhatsAppReservaService whatsapp = new WhatsAppReservaService(simulador(solicitudesWhatsApp, HttpStatus.OK),
                "v27.0", "123", "token-prueba", "5491100000000", false);
        whatsapp.enviarPrueba();
        correo.enviarEmailPrueba();

        assertThat(whatsapp.avisosActivos()).isFalse();
        assertThat(solicitudesWhatsApp.take().datos().at("/template/name").asText()).isEqualTo("hello_world");
        assertThat(solicitudesCorreo.take().datos().at("/to/0").asText()).isEqualTo("admin@example.com");
        verifyNoInteractions(smtp);
    }

    private void confirmarTransaccion(Runnable operacion) {
        TransactionSynchronizationManager.initSynchronization();
        try {
            operacion.run();
            assertThat(solicitudesCorreo).isEmpty();
            assertThat(solicitudesWhatsApp).isEmpty();
            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private static RestClient.Builder simulador(LinkedBlockingQueue<Solicitud> destino, HttpStatus estado) {
        ObjectMapper json = new ObjectMapper();
        return RestClient.builder().requestInterceptor((request, body, execution) -> {
            destino.add(new Solicitud(request.getURI().toString(), request.getHeaders().getFirst("Authorization"),
                    request.getHeaders().getFirst("Idempotency-Key"), json.readTree(body)));
            return new MockClientHttpResponse(new byte[0], estado);
        });
    }
}
