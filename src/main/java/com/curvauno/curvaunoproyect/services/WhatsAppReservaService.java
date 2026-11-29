package com.curvauno.curvaunoproyect.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class WhatsAppReservaService {

    private final RestClient cliente;
    private final String version;
    private final String numeroEmisorId;
    private final String token;
    private final String numeroAdmin;
    private final boolean avisosActivos;

    public WhatsAppReservaService(RestClient.Builder cliente,
            @Value("${WHATSAPP_GRAPH_VERSION:v27.0}") String version,
            @Value("${WHATSAPP_PHONE_NUMBER_ID:}") String numeroEmisorId,
            @Value("${WHATSAPP_ACCESS_TOKEN:}") String token,
            @Value("${WHATSAPP_ADMIN_NUMBER:}") String numeroAdmin,
            @Value("${WHATSAPP_RESERVAS_ENABLED:false}") boolean avisosActivos) {
        this.version = version.trim();
        this.numeroEmisorId = numeroEmisorId.trim();
        this.token = token.trim();
        this.numeroAdmin = numeroAdmin.trim().replaceFirst("^\\+", "");
        this.avisosActivos = avisosActivos;

        SimpleClientHttpRequestFactory conexiones = new SimpleClientHttpRequestFactory();
        conexiones.setConnectTimeout(5000);
        conexiones.setReadTimeout(5000);
        this.cliente = cliente
                .baseUrl("https://graph.facebook.com")
                .requestFactory(conexiones)
                .build();
    }

    public boolean avisosActivos() {
        return avisosActivos;
    }

    public void notificarNuevaReserva(Long reservaId, String fechaTurno) {
        enviarPlantilla(Map.of(
                "name", "nueva_reserva_admin",
                "language", Map.of("code", "es_AR"),
                "components", List.of(Map.of(
                        "type", "body",
                        "parameters", List.of(
                                Map.of("type", "text", "text", reservaId.toString()),
                                Map.of("type", "text", "text", fechaTurno))
                ))
        ));
    }

    public void enviarPrueba() {
        enviarPlantilla(Map.of("name", "hello_world", "language", Map.of("code", "en_US")));
    }

    private void enviarPlantilla(Map<String, Object> plantilla) {
        if (!version.matches("v[0-9]+\\.[0-9]+") || !numeroEmisorId.matches("[0-9]+")
                || token.isBlank() || !numeroAdmin.matches("[1-9][0-9]{7,14}")) {
            throw new IllegalStateException("Revisá WHATSAPP_PHONE_NUMBER_ID, WHATSAPP_ACCESS_TOKEN, WHATSAPP_ADMIN_NUMBER y WHATSAPP_GRAPH_VERSION.");
        }
        cliente.post()
                .uri("/{version}/{id}/messages", version, numeroEmisorId)
                .headers(headers -> headers.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "messaging_product", "whatsapp",
                        "recipient_type", "individual",
                        "to", numeroAdmin,
                        "type", "template",
                        "template", plantilla))
                .retrieve()
                .toBodilessEntity();
    }
}
