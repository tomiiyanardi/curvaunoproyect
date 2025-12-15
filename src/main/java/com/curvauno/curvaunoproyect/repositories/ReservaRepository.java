package com.curvauno.curvaunoproyect.repositories;

import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ReservaRepository extends BaseRepository<Reserva, Long> {

    // Método existente para disponibilidad
    List<Reserva> findByDetalles_Butaca_IdAndEstadoNot(Long butacaId, EstadoReserva estado);

    // Busca por el ID del objeto 'usuario' dentro de Reserva y ordena por fecha
    List<Reserva> findByUsuarioIdOrderByFechaTurnoInicioDesc(Long usuarioId);

    List<Reserva> findByFechaTurnoInicioBetweenOrderByFechaTurnoInicioAsc(LocalDateTime start, LocalDateTime end);
}