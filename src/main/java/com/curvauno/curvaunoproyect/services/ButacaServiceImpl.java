package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.dtos.ButacaStatusDto;
import com.curvauno.curvaunoproyect.entities.Butaca;
import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import com.curvauno.curvaunoproyect.repositories.BaseRepository;
import com.curvauno.curvaunoproyect.repositories.ButacaRepository;
import com.curvauno.curvaunoproyect.repositories.ReservaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class ButacaServiceImpl extends BaseServiceImpl<Butaca, Long> implements ButacaService {

    @Autowired
    private ButacaRepository butacaRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    public ButacaServiceImpl(BaseRepository<Butaca, Long> baseRepository) {
        super(baseRepository);
    }

    @Override
    public List<ButacaStatusDto> obtenerDisponibilidad(LocalDateTime inicioSolicitado, Integer duracionHoras) {
        List<Butaca> todasLasButacas = butacaRepository.findAll();
        List<ButacaStatusDto> respuesta = new ArrayList<>();

        for (Butaca butaca : todasLasButacas) {

            // --- CORRECCIÓN IMPORTANTE: VERIFICAR SI ESTÁ ACTIVO ---
            // Si el admin lo desactivó (Fuera de Servicio), lo marcamos como no disponible y saltamos
            if (butaca.getActivo() != null && !butaca.getActivo()) {
                respuesta.add(ButacaStatusDto.builder()
                        .id(butaca.getId())
                        .nombre(butaca.getNombre())
                        .disponible(false)
                        .motivo("Fuera de Servicio") // El frontend mostrará esto en rojo/gris
                        .build());
                continue; // Pasamos a la siguiente butaca sin revisar reservas
            }
            // -------------------------------------------------------

            boolean estaOcupada = false;
            String motivo = "Disponible";

            List<Reserva> reservas = reservaRepository.findByDetalles_Butaca_IdAndEstadoNot(butaca.getId(), EstadoReserva.CANCELADA);

            for (Reserva existente : reservas) {
                LocalDateTime inicioExistente = existente.getFechaTurnoInicio();
                LocalDateTime finExistente = inicioExistente.plusHours(existente.getDuracionHoras());
                LocalDateTime finSolicitado = inicioSolicitado.plusHours(duracionHoras);

                boolean haySolapamiento = inicioSolicitado.isBefore(finExistente) && inicioExistente.isBefore(finSolicitado);

                if (haySolapamiento) {
                    if (existente.getEstado() == EstadoReserva.PENDIENTE_PAGO) {
                        long minutos = ChronoUnit.MINUTES.between(existente.getFechaCreacion(), LocalDateTime.now());

                        if (minutos >= 5) {
                            continue;
                        } else {
                            estaOcupada = true;
                            motivo = "En proceso de pago";
                            break;
                        }
                    } else {
                        estaOcupada = true;
                        motivo = "Reservada";
                        break;
                    }
                }
            }

            respuesta.add(ButacaStatusDto.builder()
                    .id(butaca.getId())
                    .nombre(butaca.getNombre())
                    .disponible(!estaOcupada)
                    .motivo(motivo)
                    .build());
        }

        return respuesta;
    }
}