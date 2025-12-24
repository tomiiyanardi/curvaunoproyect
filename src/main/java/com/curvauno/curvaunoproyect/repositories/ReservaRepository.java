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

    // --- SIN GUIONES BAJOS (Como lo pediste) ---
    // Spring Data JPA intentará resolver "UsuarioId" como la propiedad "id" dentro de "usuario"
    List<Reserva> findByUsuarioIdOrderByFechaTurnoInicioDesc(Long usuarioId);

    // Para el panel de admin
    List<Reserva> findByFechaTurnoInicioBetweenOrderByFechaTurnoInicioAsc(LocalDateTime start, LocalDateTime end);

    // Método necesario para el borrado en cascada del UsuarioController
    List<Reserva> findByUsuarioId(Long usuarioId);
}