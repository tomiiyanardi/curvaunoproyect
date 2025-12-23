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
    private String webhookUrl;

    // URL de tu Frontend en producción (Vercel)
    // Apuntamos a /reservar para que el useEffect de React detecte el pago y muestre el modal.
    private static final String URL_FRONTEND_EXITO = "https://curva-uno-front.vercel.app/reservar";

    public String crearPreferencia(Reserva reserva) {
        try {
            MercadoPagoConfig.setAccessToken(accessToken);

            // 1. ITEM A COBRAR
            PreferenceItemRequest itemRequest = PreferenceItemRequest.builder()
                    .title("Seña Reserva Simulador")
                    .quantity(1)
                    .unitPrice(reserva.getMontoSeniaPactado())
                    .currencyId("ARS")
                    .build();

            List<PreferenceItemRequest> items = new ArrayList<>();
            items.add(itemRequest);

            // 2. BACK URLS (A DÓNDE VUELVE EL USUARIO)
            // Configuramos para que vuelva directo al Frontend
            PreferenceBackUrlsRequest backUrls = PreferenceBackUrlsRequest.builder()
                    .success(URL_FRONTEND_EXITO)
                    .pending(URL_FRONTEND_EXITO)
                    .failure(URL_FRONTEND_EXITO)
                    .build();

            // 3. PREFERENCIA COMPLETA
            PreferenceRequest preferenceRequest = PreferenceRequest.builder()
                    .items(items)
                    .backUrls(backUrls)
                    .autoReturn("approved")      // IMPORTANTE: Redirige automáticamente sin esperar 5s
                    .notificationUrl(webhookUrl) // El webhook sigue avisando al backend en segundo plano
                    .externalReference(reserva.getId().toString())
                    .build();

            PreferenceClient client = new PreferenceClient();
            Preference preference = client.create(preferenceRequest);

            return preference.getInitPoint();

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}