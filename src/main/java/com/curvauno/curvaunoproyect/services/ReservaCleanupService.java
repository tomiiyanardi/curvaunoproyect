package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import com.curvauno.curvaunoproyect.repositories.ReservaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class ReservaCleanupService {
    private final ReservaRepository reservas;
    private final ReservaService reservaService;

    @Scheduled(fixedRate = 60000)
    public void gestionarCicloDeReservas() {
        LocalDateTime ahora = LocalDateTime.now(PromocionService.ZONA);
        for (var reserva : reservas.findByEstadoAndFechaTurnoInicioBefore(EstadoReserva.CONFIRMADA_SENA, ahora)) {
            try {
                reservaService.completarReservaVencida(reserva.getId());
            } catch (NoSuchElementException eliminadaDuranteLimpieza) {
                // La reserva ya fue eliminada.
            }
        }
    }
}
