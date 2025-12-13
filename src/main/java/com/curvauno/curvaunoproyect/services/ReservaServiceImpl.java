package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.DetalleReserva;
import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import com.curvauno.curvaunoproyect.repositories.BaseRepository;
import com.curvauno.curvaunoproyect.repositories.ReservaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class ReservaServiceImpl extends BaseServiceImpl<Reserva, Long> implements ReservaService {


    @Autowired
    private ReservaRepository reservaRepository;

    public ReservaServiceImpl(BaseRepository<Reserva, Long> baseRepository) {
        super(baseRepository);
    }

    @Override
    @Transactional
    public Reserva save(Reserva reserva) throws Exception {
        try {
            if (reserva.getFechaCreacion() == null) {
                reserva.setFechaCreacion(LocalDateTime.now());
            }

            if (reserva.getFechaTurnoInicio().isBefore(LocalDateTime.now())) {
                throw new Exception("Error: No puedes reservar en el pasado.");
            }

            LocalDateTime inicioSolicitado = reserva.getFechaTurnoInicio();
            LocalDateTime finSolicitado = inicioSolicitado.plusHours(reserva.getDuracionHoras());


            if (reserva.getDetalles() != null) {
                for (DetalleReserva detalleNuevo : reserva.getDetalles()) {

                    detalleNuevo.setReserva(reserva);
                    Long butacaId = detalleNuevo.getButaca().getId();

                    List<Reserva> reservasExistentes = reservaRepository.findByDetalles_Butaca_IdAndEstadoNot(butacaId, EstadoReserva.CANCELADA);

                    for (Reserva existente : reservasExistentes) {

                        if (existente.getId() != null && existente.getId().equals(reserva.getId())) {
                            continue;
                        }

                        // --- LÓGICA DE LOS 5 MINUTOS ---
                        if (existente.getEstado() == EstadoReserva.PENDIENTE_PAGO) {
                            LocalDateTime fechaCreacion = existente.getFechaAlta() != null ? existente.getFechaAlta() : existente.getFechaCreacion();

                            long minutosPasados = ChronoUnit.MINUTES.between(fechaCreacion, LocalDateTime.now());

                            if (minutosPasados >= 1) {
                                continue;
                            }
                        }

                        LocalDateTime inicioExistente = existente.getFechaTurnoInicio();
                        LocalDateTime finExistente = inicioExistente.plusHours(existente.getDuracionHoras());

                        boolean haySolapamiento = inicioSolicitado.isBefore(finExistente) && inicioExistente.isBefore(finSolicitado);

                        if (haySolapamiento) {
                            throw new Exception("CONFLICTO: La Butaca ya está reservada o en proceso de pago (menos de 5 min).");
                        }
                    }
                }
            }
            return super.save(reserva);

        } catch (Exception e) {
            e.printStackTrace();
            throw new Exception(e.getMessage());
        }
    }
}