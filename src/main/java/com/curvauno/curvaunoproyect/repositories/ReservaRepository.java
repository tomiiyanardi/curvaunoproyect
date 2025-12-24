package com.curvauno.curvaunoproyect.repositories;

import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ReservaRepository extends BaseRepository<Reserva, Long> {

    // Método existente para disponibilidad (verificar choques)
    List<Reserva> findByDetalles_Butaca_IdAndEstadoNot(Long butacaId, EstadoReserva estado);

    // --- CORRECCIÓN AQUÍ ---
    // Agregamos el guion bajo "_" entre Usuario e Id (findByUsuario_Id...)
    // Esto fuerza a JPA a buscar dentro del objeto Usuario.
    List<Reserva> findByUsuario_IdOrderByFechaTurnoInicioDesc(Long usuarioId);

    // Para el panel de admin (filtro por fechas)
    List<Reserva> findByFechaTurnoInicioBetweenOrderByFechaTurnoInicioAsc(LocalDateTime start, LocalDateTime end);

    // Método auxiliar por si lo necesitas en algún lado (buscar solo por usuario sin orden)
    List<Reserva> findByUsuario_Id(Long usuarioId);
}