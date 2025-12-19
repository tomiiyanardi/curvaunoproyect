package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Reserva;
import com.mercadopago.MercadoPagoConfig;
import com.mercadopago.client.preference.PreferenceBackUrlsRequest;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.resources.preference.Preference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class MercadoPagoService {

    @Value("${mp.access.token}")
    private String accessToken;

    @Value("${mp.webhook.url}")
    private String webhookUrl; // Ej: https://xxxx.ngrok.../api/pagos/webhook

    public String crearPreferencia(Reserva reserva) {
        try {
            MercadoPagoConfig.setAccessToken(accessToken);

            // 1. ESTRATEGIA PUENTE:
            // Usamos la URL de Ngrok (webhookUrl) pero cambiamos el final.
            // De ".../webhook" pasamos a ".../success" para apuntar al nuevo método del controller.
            // Al ser HTTPS (Ngrok), Mercado Pago permite el auto-retorno.
            String urlPuente = webhookUrl.replace("/webhook", "/success");

            System.out.println("DEBUG: URL Puente (Ngrok): " + urlPuente);

            // 2. ITEM A COBRAR
            PreferenceItemRequest itemRequest = PreferenceItemRequest.builder()
                    .title("Seña Reserva Simulador")
                    .quantity(1)
                    .unitPrice(reserva.getMontoSeniaPactado())
                    .currencyId("ARS")
                    .build();

            List<PreferenceItemRequest> items = new ArrayList<>();
            items.add(itemRequest);

            // 3. BACK URLS
            // Configuramos todas para que vayan al puente
            PreferenceBackUrlsRequest backUrls = PreferenceBackUrlsRequest.builder()
                    .success(urlPuente)
                    .pending(urlPuente)
                    .failure(urlPuente)
                    .build();

            // 4. PREFERENCIA COMPLETA
            PreferenceRequest preferenceRequest = PreferenceRequest.builder()
                    .items(items)
                    .backUrls(backUrls)
                    .autoReturn("approved")      // <--- AHORA SÍ: Descomentado y funcionando
                    .notificationUrl(webhookUrl)
                    .externalReference(reserva.getId().toString())
                    .build();

            PreferenceClient client = new PreferenceClient();
            Preference preference = client.create(preferenceRequest);

            System.out.println(">>> LINK CREADO: " + preference.getInitPoint());
            return preference.getInitPoint();

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}