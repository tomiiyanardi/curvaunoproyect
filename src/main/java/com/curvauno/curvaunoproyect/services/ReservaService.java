package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Reserva;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservaService extends BaseService<Reserva, Long> {
    List<Reserva> obtenerReservasPorUsuario(Long idUsuario);
    Reserva reprogramarReserva(Long idReserva, Long idUsuario, LocalDateTime nuevaFecha, List<Long> nuevasButacasIds);
}
