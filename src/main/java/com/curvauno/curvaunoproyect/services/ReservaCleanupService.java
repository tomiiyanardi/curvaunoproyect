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

    @Scheduled(fixedRate = 60000) // Se ejecuta cada 1 minuto
    @Transactional
    public void gestionarCicloDeReservas() {
        LocalDateTime ahora = LocalDateTime.now();
        List<Reserva> reservas = reservaRepository.findAll();

        for (Reserva r : reservas) {

            // Calculamos la hora exacta en la que el usuario debe bajarse del simulador
            LocalDateTime horaFinDelTurno = r.getFechaTurnoInicio().plusHours(r.getDuracionHoras());

            // 1. CIERRE AUTOMÁTICO (Aquí pasa a COMPLETADA)
            if (r.getEstado() == EstadoReserva.CONFIRMADA_SENA && horaFinDelTurno.isBefore(ahora)) {
                r.setEstado(EstadoReserva.COMPLETADA);
                reservaRepository.save(r);
                System.out.println("Cierre Automático: Reserva ID " + r.getId() + " COMPLETADA (El turno terminó).");
            }

            // 2. PROTECCIÓN DE BUTACA (Si llega la hora de jugar y sigue PENDIENTE_PAGO)
            if (r.getEstado() == EstadoReserva.PENDIENTE_PAGO && r.getFechaTurnoInicio().isBefore(ahora)) {
                r.setEstado(EstadoReserva.CANCELADA);
                reservaRepository.save(r);
                System.out.println("Limpieza: Reserva ID " + r.getId() + " CANCELADA por falta de confirmación de pago antes de la carrera.");
            }
        }
    }
}