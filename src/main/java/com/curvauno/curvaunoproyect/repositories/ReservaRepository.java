package com.curvauno.curvaunoproyect.repositories;

import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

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

    List<Reserva> findByUsuarioIdAndEstado(Long usuarioId, EstadoReserva estado);

    Optional<Reserva> findFirstByUsuarioIdOrderByFechaCreacionDesc(Long usuarioId);

}