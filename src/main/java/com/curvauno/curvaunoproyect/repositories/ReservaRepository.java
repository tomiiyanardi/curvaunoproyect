package com.curvauno.curvaunoproyect.repositories;

import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReservaRepository extends BaseRepository<Reserva, Long> {
    // "Busca Reservas donde en sus Detalles, la Butaca tenga ID tal, y el Estado NO sea tal"
    List<Reserva> findByDetalles_Butaca_IdAndEstadoNot(Long butacaId, EstadoReserva estado);
}