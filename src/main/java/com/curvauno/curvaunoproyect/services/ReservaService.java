package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.dtos.ReservaRequest; // <--- Importante
import com.curvauno.curvaunoproyect.entities.Reserva;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservaService extends BaseService<Reserva, Long> {


    Reserva crearReservaDesdeRequest(ReservaRequest request) throws Exception;

    List<Reserva> obtenerReservasPorUsuario(Long idUsuario);

    Reserva confirmarReserva(Long idReserva) throws Exception;

    // Agregado throws Exception para coincidir con la implementación
    Reserva reprogramarReserva(Long idReserva, Long idUsuario, LocalDateTime nuevaFecha, List<Long> nuevasButacasIds) throws Exception;
}