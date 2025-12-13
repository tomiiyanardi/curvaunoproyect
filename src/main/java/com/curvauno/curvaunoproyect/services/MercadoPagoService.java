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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class MercadoPagoService {

    @Value("${mp.access.token}")
    private String accessToken;

    @Value("${mp.redirect.url}")
    private String redirectUrl;

    public String crearPreferencia(Reserva reserva) {
        try {
            MercadoPagoConfig.setAccessToken(accessToken);

            // ... (Toda la parte de PreferenceItemRequest y BackUrls igual que antes) ...
            // Asegúrate de que este código intermedio siga ahí

            PreferenceItemRequest itemRequest = PreferenceItemRequest.builder()
                    .title("Seña Reserva Simulador")
                    .quantity(1)
                    .unitPrice(reserva.getMontoSeniaPactado())
                    .currencyId("ARS")
                    .build();

            List<PreferenceItemRequest> items = new ArrayList<>();
            items.add(itemRequest);

            PreferenceBackUrlsRequest backUrls = PreferenceBackUrlsRequest.builder()
                    .success(redirectUrl + "/success")
                    .pending(redirectUrl + "/pending")
                    .failure(redirectUrl + "/failure")
                    .build();

            PreferenceRequest preferenceRequest = PreferenceRequest.builder()
                    .items(items)
                    .backUrls(backUrls)
                    .autoReturn("approved")
                    .externalReference(reserva.getId().toString())
                    .build();

            PreferenceClient client = new PreferenceClient();
            Preference preference = client.create(preferenceRequest);

            return preference.getInitPoint();

        } catch (com.mercadopago.exceptions.MPApiException apiException) {
            // AQUÍ ESTÁ LA CLAVE: Imprimimos la respuesta completa de MP
            System.out.println("-------------- ERROR MERCADO PAGO API --------------");
            System.out.println(apiException.getApiResponse().getContent());
            System.out.println("----------------------------------------------------");
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}