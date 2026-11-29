package com.curvauno.curvaunoproyect;

import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import com.curvauno.curvaunoproyect.repositories.ButacaRepository;
import com.curvauno.curvaunoproyect.repositories.ReservaRepository;
import com.curvauno.curvaunoproyect.repositories.UsuarioRepository;
import com.curvauno.curvaunoproyect.services.PromocionService;
import com.curvauno.curvaunoproyect.services.ReservaCleanupService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=${CURVA_TEST_DATABASE_URL}",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "ADMIN_PASSWORD=AdminDePrueba123",
        "WHATSAPP_RESERVAS_ENABLED=false",
        "MAIL_USERNAME=",
        "ADMIN_EMAIL="
})
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "CURVA_TEST_DATABASE_URL", matches = "jdbc:postgresql://127\\.0\\.0\\.1:.*")
class BeneficiosIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UsuarioRepository usuarios;
    @Autowired ButacaRepository butacas;
    @Autowired ReservaRepository reservas;
    @Autowired ReservaCleanupService limpiezaReservas;

    @Test
    void registraConsentimientoSeparadoYCobraPremiosUnaSolaVezHastaSuEntrega() throws Exception {
        String admin = resultado(post("/api/auth/login"), Map.of(
                "email", "admin@curvauno.com", "password", "AdminDePrueba123"), null).path("token").asText();
        String email = "piloto." + UUID.randomUUID().toString().replace("-", "") + "@gmail.com";
        JsonNode alta = resultado(post("/api/auth/register"), Map.of(
                "email", email, "nombre", "Piloto de prueba", "password", "PilotoDePrueba123"), null);
        long usuarioId = alta.path("usuario").path("id").asLong();
        String piloto = alta.path("token").asText();
        Usuario usuario = usuarios.findById(usuarioId).orElseThrow();
        usuario.setPuntos(40);
        usuario.setSellos(7);
        usuarios.save(usuario);

        LocalDate hoy = LocalDate.now(PromocionService.ZONA);
        LocalDate turno = hoy.with(TemporalAdjusters.next(DayOfWeek.WEDNESDAY));
        Map<String, String> oferta = Map.of("desde", hoy.toString(), "hasta", turno.plusDays(7).toString(),
                "razonSocial", "Curva Uno prueba", "cuit", "20123456789", "domicilio", "Mendoza",
                "contacto", "privacidad@example.com", "condiciones", "", "privacidad", "Términos de prueba.");
        mvc.perform(post("/api/admin/promocion").header("Authorization", bearer(piloto))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(oferta)))
                .andExpect(status().isForbidden());
        long promoId = resultado(post("/api/admin/promocion"), oferta, admin).path("id").asLong();

        aceptar(promoId, false, piloto);
        assertThat(csv(admin)).doesNotContain(email);
        aceptar(promoId, true, piloto);
        assertThat(csv(admin)).contains(email);
        mvc.perform(delete("/api/beneficios/promociones-email").header("Authorization", bearer(piloto)))
                .andExpect(status().isNoContent());
        assertThat(csv(admin)).doesNotContain(email);

        String foto = "data:image/webp;base64,UklGRiIAAABXRUJQVlA4IBYAAAAwAQCdASoBAAEADsD+JaQAA3AAAAAA";
        JsonNode item = resultado(post("/api/admin/mercado"),
                Map.of("nombre", "Bebida", "puntos", 20, "stock", 1, "activo", true, "imagen", foto), admin);
        JsonNode catalogo = resultado(get("/api/beneficios/mercado"), null, piloto);
        assertThat(catalogo.get(0).path("imagen").asText()).isEqualTo(foto);
        JsonNode pasaporte = resultado(put("/api/admin/mercado/pasaporte"),
                Map.of("nombre", "Butaca de premio", "activo", true), admin);
        String itemUrl = "/api/beneficios/mercado/" + item.path("id").asLong() + "/canjear";
        Map<String, Object> compra = Map.of("version", item.path("version").asLong(), "operacion", UUID.randomUUID());
        JsonNode primerCanje = resultado(post(itemUrl), compra, piloto);
        assertThat(resultado(post(itemUrl), compra, piloto).path("id").asLong())
                .isEqualTo(primerCanje.path("id").asLong());
        resultado(post("/api/beneficios/mercado/" + pasaporte.path("id").asLong() + "/canjear"),
                Map.of("version", pasaporte.path("version").asLong(), "operacion", UUID.randomUUID()), piloto);
        JsonNode saldo = resultado(get("/api/beneficios/canjes"), null, piloto);
        assertThat(saldo.path("puntos").asInt()).isEqualTo(20);
        assertThat(saldo.path("puntosPorButaca").asInt()).isEqualTo(15);
        assertThat(saldo.path("sellos").asInt()).isEqualTo(1);
        assertThat(saldo.path("canjes").size()).isEqualTo(2);

        var butacasTurno = butacas.findAll().stream().filter(b -> !Boolean.TRUE.equals(b.getEsVip()))
                .limit(2).map(b -> Map.of("butaca", Map.of("id", b.getId()))).toList();
        long butaca = butacasTurno.get(0).get("butaca").get("id");
        Map<String, Object> datosReserva = Map.of("fechaTurnoInicio", turno + "T20:00:00", "duracionHoras", 1,
                "promocionId", promoId, "usuario", Map.of("id", usuarioId),
                "detalles", butacasTurno);
        JsonNode reserva = resultado(post("/api/reservas/crear"), datosReserva, piloto);
        long reservaId = reserva.path("id").asLong();
        assertThat(reserva.path("precioTotalPactado").decimalValue()).isEqualByComparingTo("13600.00");
        assertThat(reserva.path("montoSeniaPactado").decimalValue()).isEqualByComparingTo("8000.00");
        var pendiente = reservas.findById(reservaId).orElseThrow();
        pendiente.setFechaCreacion(LocalDateTime.now(PromocionService.ZONA).minusMinutes(20));
        reservas.save(pendiente);
        assertThat(estadoButaca(butaca, turno).path("disponible").asBoolean()).isFalse();
        assertThat(estadoButaca(butaca, turno).path("motivo").asText()).isEqualTo("En proceso de pago");

        pendiente.setFechaTurnoInicio(hoy.minusDays(1).atTime(20, 0));
        reservas.save(pendiente);
        limpiezaReservas.gestionarCicloDeReservas();
        assertThat(reservas.findById(reservaId).orElseThrow().getEstado()).isEqualTo(EstadoReserva.PENDIENTE_PAGO);
        pendiente.setFechaTurnoInicio(turno.atTime(20, 0));
        reservas.save(pendiente);
        JsonNode listado = resultado(get("/api/admin/reservas-rango").param("desde", turno.toString())
                .param("hasta", turno.toString()), null, admin);
        assertThat(listado.get(0).path("canjes").size()).isEqualTo(2);

        long canjeId = primerCanje.path("id").asLong();
        mvc.perform(put("/api/admin/canjes/" + canjeId + "/entregar").header("Authorization", bearer(admin)))
                .andExpect(status().isConflict());
        ObjectNode configuracion = (ObjectNode) resultado(get("/api/configuracion"), null, null).get(0);
        String configUrl = "/api/configuracion/" + configuracion.path("id").asLong();
        for (double invalido : List.of(30.5, -1.0)) {
            configuracion.put("puntosPorButaca", invalido);
            mvc.perform(put(configUrl).header("Authorization", bearer(admin))
                    .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(configuracion)))
                    .andExpect(status().isBadRequest());
        }
        configuracion.put("puntosPorButaca", 30);
        assertThat(resultado(put(configUrl), configuracion, admin).path("puntosPorButaca").asInt()).isEqualTo(30);
        configuracion.remove("puntosPorButaca");
        assertThat(resultado(put(configUrl), configuracion, admin).path("puntosPorButaca").asInt()).isEqualTo(30);

        mvc.perform(put("/api/admin/reservas/" + reservaId + "/confirmar").header("Authorization", bearer(admin)))
                .andExpect(status().isOk());
        JsonNode saldoConfirmado = resultado(get("/api/beneficios/canjes"), null, piloto);
        assertThat(saldoConfirmado.path("puntos").asInt()).isEqualTo(80);
        assertThat(saldoConfirmado.path("puntosPorButaca").asInt()).isEqualTo(30);
        assertThat(saldoConfirmado.path("sellos").asInt()).isEqualTo(2);
        mvc.perform(put("/api/admin/reservas/" + reservaId + "/confirmar").header("Authorization", bearer(admin)))
                .andExpect(status().isBadRequest());
        assertThat(resultado(get("/api/beneficios/canjes"), null, piloto).path("puntos").asInt()).isEqualTo(80);
        assertThat(estadoButaca(butaca, turno).path("motivo").asText()).isEqualTo("Reservada");
        assertThat(resultado(put("/api/admin/canjes/" + canjeId + "/entregar"), null, admin)
                .path("entregadoEn").isTextual()).isTrue();
        mvc.perform(put("/api/admin/reservas/" + reservaId + "/cancelar").header("Authorization", bearer(admin)))
                .andExpect(status().isOk());
        assertThat(estadoButaca(butaca, turno).path("disponible").asBoolean()).isTrue();
        JsonNode despues = resultado(get("/api/beneficios/canjes"), null, piloto);
        assertThat(despues.path("canjes").get(0).path("reservaId").isNull()).isTrue();
        assertThat(despues.path("canjes").get(1).path("reservaId").asLong()).isEqualTo(reservaId);

        JsonNode avisos = resultado(get("/api/admin/notificaciones"), null, admin);
        long aviso = avisos.get(0).path("id").asLong();
        mvc.perform(put("/api/admin/notificaciones/vistas").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("ids", List.of(aviso)))))
                .andExpect(status().isNoContent());
        assertThat(resultado(get("/api/admin/notificaciones"), null, admin).get(0).path("id").asLong())
                .isNotEqualTo(aviso);
    }

    private JsonNode estadoButaca(long id, LocalDate turno) throws Exception {
        for (JsonNode butaca : resultado(get("/api/butacas/disponibilidad")
                .param("fecha", turno + "T20:00:00").param("horas", "1"), null, null)) {
            if (butaca.path("id").asLong() == id) return butaca;
        }
        throw new AssertionError("No se encontró la butaca " + id);
    }

    private JsonNode resultado(MockHttpServletRequestBuilder request, Object datos, String token) throws Exception {
        if (token != null) request.header("Authorization", bearer(token));
        if (datos != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(datos));
        return json.readTree(mvc.perform(request).andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsByteArray());
    }

    private void aceptar(long promoId, boolean optIn, String token) throws Exception {
        mvc.perform(post("/api/beneficios/aceptacion").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("promocionId", promoId, "promocionesEmail", optIn))))
                .andExpect(status().isNoContent());
    }

    private String csv(String token) throws Exception {
        return mvc.perform(get("/api/admin/promociones-email.csv").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
