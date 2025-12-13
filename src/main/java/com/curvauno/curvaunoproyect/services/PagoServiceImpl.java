package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Pago;
import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import com.curvauno.curvaunoproyect.repositories.BaseRepository;
import com.curvauno.curvaunoproyect.repositories.PagoRepository;
import com.curvauno.curvaunoproyect.repositories.ReservaRepository;
import com.mercadopago.MercadoPagoConfig;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.resources.payment.Payment;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class PagoServiceImpl extends BaseServiceImpl<Pago, Long> implements PagoService {

    @Autowired
    private PagoRepository pagoRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @Value("${mp.access.token}")
    private String accessToken;

    public PagoServiceImpl(BaseRepository<Pago, Long> baseRepository) {
        super(baseRepository);
    }

    @Transactional
    public void procesarNotificacion(String id, String topic) throws Exception {
        if (!topic.equals("payment")) {
            return;
        }

        MercadoPagoConfig.setAccessToken(accessToken);

        // Consulta el pago a MP
        PaymentClient client = new PaymentClient();
        Long paymentId = Long.parseLong(id);
        Payment payment = client.get(paymentId);

        if ("approved".equals(payment.getStatus())) {

            // Busca la reserva asociada
            String reservaIdStr = payment.getExternalReference();
            if (reservaIdStr == null) return; // Validación extra por si acaso

            Long reservaId = Long.parseLong(reservaIdStr);

            Reserva reserva = reservaRepository.findById(reservaId)
                    .orElseThrow(() -> new Exception("Reserva no encontrada con ID: " + reservaId));

            if (reserva.getEstado() == EstadoReserva.CONFIRMADA_SENA) {
                return;
            }

            // Guarda el Pago
            Pago nuevoPago = new Pago();
            nuevoPago.setMpPaymentId(String.valueOf(payment.getId()));
            nuevoPago.setMpStatus(payment.getStatus());
            nuevoPago.setMontoPagado(payment.getTransactionAmount());
            nuevoPago.setFechaPago(LocalDateTime.now());
            nuevoPago = pagoRepository.save(nuevoPago);

            //Actualizo la Reserva
            reserva.setPago(nuevoPago);
            reserva.setEstado(EstadoReserva.CONFIRMADA_SENA);
            reservaRepository.save(reserva);

            System.out.println("¡PAGO EXITOSO! Reserva #" + reservaId + " confirmada.");
        }
    }
}