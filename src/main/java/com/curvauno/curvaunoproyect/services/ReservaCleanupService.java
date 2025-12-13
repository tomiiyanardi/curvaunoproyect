package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import com.curvauno.curvaunoproyect.repositories.ReservaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReservaCleanupService {

    @Autowired
    private ReservaRepository reservaRepository;

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void cancelarReservasExpiradas() {
        LocalDateTime hace5Minutos = LocalDateTime.now().minusMinutes(5);

        List<Reserva> pendientes = reservaRepository.findAll();

        for (Reserva r : pendientes) {
            if (r.getEstado() == EstadoReserva.PENDIENTE_PAGO &&
                    r.getFechaAlta().isBefore(hace5Minutos)) {

                r.setEstado(EstadoReserva.CANCELADA);
                reservaRepository.save(r);
                System.out.println("Reserva ID " + r.getId() + " cancelada por tiempo de espera agotado.");
            }
        }
    }
}