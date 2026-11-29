package com.curvauno.curvaunoproyect.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class ResendEmailService {

    private final RestClient cliente;
    private final String clave;
    private final String remitente;

    public ResendEmailService(RestClient.Builder cliente,
            @Value("${RESEND_API_KEY:}") String clave,
            @Value("${RESEND_FROM:Curva Uno Sim Racing <reservas@novedades.curvauno.ar>}") String remitente) {
        this.clave = clave.trim();
        this.remitente = remitente.trim();

        SimpleClientHttpRequestFactory conexiones = new SimpleClientHttpRequestFactory();
        conexiones.setConnectTimeout(5000);
        conexiones.setReadTimeout(5000);
        this.cliente = cliente.baseUrl("https://api.resend.com").requestFactory(conexiones).build();
    }

    public boolean habilitado() {
        return !clave.isEmpty();
    }

    public void enviar(String destinatario, String asunto, String mensaje, String claveEnvio) {
        if (remitente.isEmpty()) {
            throw new IllegalStateException("Configurá RESEND_FROM con un remitente del dominio verificado.");
        }
        cliente.post()
                .uri("/emails")
                .headers(headers -> {
                    headers.setBearerAuth(clave);
                    headers.set("Idempotency-Key", claveEnvio);
                })
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("from", remitente, "to", List.of(destinatario),
                        "subject", asunto, "text", mensaje))
                .retrieve()
                .toBodilessEntity();
    }
}
