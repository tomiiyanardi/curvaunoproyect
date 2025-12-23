package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.dtos.ReservaRequest;
import com.curvauno.curvaunoproyect.entities.Butaca;
import com.curvauno.curvaunoproyect.entities.DetalleReserva;
import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import com.curvauno.curvaunoproyect.enums.TipoReserva;
import com.curvauno.curvaunoproyect.repositories.BaseRepository;
import com.curvauno.curvaunoproyect.repositories.ButacaRepository;
import com.curvauno.curvaunoproyect.repositories.ReservaRepository;
import com.curvauno.curvaunoproyect.repositories.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReservaServiceImpl extends BaseServiceImpl<Reserva, Long> implements ReservaService {

    @Autowired
    private ReservaRepository reservaRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private ButacaRepository butacaRepository;

    public ReservaServiceImpl(BaseRepository<Reserva, Long> baseRepository) {
        super(baseRepository);
    }

    @Override
    @Transactional
    public Reserva crearReservaDesdeRequest(ReservaRequest request) throws Exception {

        // 1. Validar y Buscar Usuario
        if (request.getUsuario() == null || request.getUsuario().getId() == null) {
            throw new Exception("El usuario es obligatorio");
        }

        Usuario usuario = usuarioRepository.findById(request.getUsuario().getId())
                .orElseThrow(() -> new Exception("Usuario no encontrado ID: " + request.getUsuario().getId()));

        // 2. Instanciar Reserva
        Reserva nuevaReserva = new Reserva();
        nuevaReserva.setFechaTurnoInicio(request.getFechaTurnoInicio());
        nuevaReserva.setDuracionHoras(request.getDuracionHoras());
        nuevaReserva.setUsuario(usuario);

        // Valores por defecto
        nuevaReserva.setEstado(EstadoReserva.PENDIENTE_PAGO);
        nuevaReserva.setTipo(TipoReserva.INDIVIDUAL_O_MEZCLADA);
        nuevaReserva.setFechaCreacion(LocalDateTime.now());
        nuevaReserva.setReprogramada(false); // Inicializamos en false

        // 3. Procesar Detalles
        List<DetalleReserva> detallesReales = new ArrayList<>();
        BigDecimal totalCalculado = BigDecimal.ZERO;

        if (request.getDetalles() != null) {
            for (ReservaRequest.DetalleRequestDto detDto : request.getDetalles()) {

                if (detDto.getButaca() == null || detDto.getButaca().getId() == null) {
                    throw new Exception("Id de butaca inválido en el detalle");
                }

                Butaca butaca = butacaRepository.findById(detDto.getButaca().getId())
                        .orElseThrow(() -> new Exception("Butaca no encontrada ID: " + detDto.getButaca().getId()));

                DetalleReserva detalle = new DetalleReserva();
                detalle.setButaca(butaca);
                detalle.setPrecioUnitario(detDto.getPrecioUnitario());

                totalCalculado = totalCalculado.add(detDto.getPrecioUnitario());
                detallesReales.add(detalle);
            }
        }

        nuevaReserva.setDetalles(detallesReales);
        nuevaReserva.setPrecioTotalPactado(totalCalculado);
        nuevaReserva.setMontoSeniaPactado(totalCalculado);

        // 4. Guardar
        return this.save(nuevaReserva);
    }

    @Override
    @Transactional
    public Reserva save(Reserva reserva) { // Quitamos throws Exception de la firma override estándar si BaseService no lo tiene, pero mantenemos try-catch interno
        try {
            if (reserva.getFechaCreacion() == null) {
                reserva.setFechaCreacion(LocalDateTime.now());
            }

            if (reserva.getFechaTurnoInicio().isBefore(LocalDateTime.now())) {
                throw new RuntimeException("Error: No puedes reservar en el pasado.");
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

                        if (existente.getEstado() == EstadoReserva.PENDIENTE_PAGO) {
                            LocalDateTime fechaRef = existente.getFechaCreacion();
                            long minutosPasados = ChronoUnit.MINUTES.between(fechaRef, LocalDateTime.now());
                            if (minutosPasados >= 5) continue;
                        }

                        LocalDateTime inicioExistente = existente.getFechaTurnoInicio();
                        LocalDateTime finExistente = inicioExistente.plusHours(existente.getDuracionHoras());

                        boolean haySolapamiento = inicioSolicitado.isBefore(finExistente) && inicioExistente.isBefore(finSolicitado);

                        if (haySolapamiento) {
                            throw new RuntimeException("CONFLICTO: La Butaca " + detalleNuevo.getButaca().getNombre() + " ya está ocupada en ese horario.");
                        }
                    }
                }
            }
            return super.save(reserva);

        } catch (Exception e) {
            // Convertimos Exception a RuntimeException para no romper la firma de BaseService.save si no declara checked exceptions
            throw new RuntimeException(e.getMessage());
        }
    }

    @Override
    public List<Reserva> obtenerReservasPorUsuario(Long idUsuario) {
        return reservaRepository.findByUsuarioIdOrderByFechaTurnoInicioDesc(idUsuario);
    }

    @Override
    @Transactional
    public Reserva reprogramarReserva(Long idReserva, Long idUsuario, LocalDateTime nuevaFecha, List<Long> nuevasButacasIds) {
        Reserva reserva = reservaRepository.findById(idReserva)
                .orElseThrow(() -> new RuntimeException("Reserva no encontrada"));

        // 1. Validaciones básicas
        // Nota: Permitimos que el Admin pase aunque el ID no coincida (controlado en Controller)
        // Si queremos estricto para usuario normal:
        // if (!reserva.getUsuario().getId().equals(idUsuario)) { ... }

        if (reserva.getFechaTurnoInicio().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("No se pueden modificar reservas pasadas");
        }
        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new RuntimeException("No se puede modificar una reserva cancelada");
        }

        if (nuevasButacasIds.size() != reserva.getDetalles().size()) {
            throw new RuntimeException("Debes seleccionar la misma cantidad de simuladores (" + reserva.getDetalles().size() + ")");
        }

        // 2. VALIDAR DISPONIBILIDAD
        for (Long idButaca : nuevasButacasIds) {
            List<Reserva> conflictos = reservaRepository.findByDetalles_Butaca_IdAndEstadoNot(idButaca, EstadoReserva.CANCELADA);

            for (Reserva conflicto : conflictos) {
                if (conflicto.getId().equals(idReserva)) continue;

                LocalDateTime inicio = conflicto.getFechaTurnoInicio();
                LocalDateTime fin = inicio.plusHours(conflicto.getDuracionHoras());
                LocalDateTime nuevoFin = nuevaFecha.plusHours(reserva.getDuracionHoras());

                boolean choca = nuevaFecha.isBefore(fin) && inicio.isBefore(nuevoFin);

                if (choca) {
                    if (conflicto.getEstado() == EstadoReserva.PENDIENTE_PAGO) {
                        long minutos = ChronoUnit.MINUTES.between(conflicto.getFechaCreacion(), LocalDateTime.now());
                        if (minutos < 5) throw new RuntimeException("El simulador seleccionado está en proceso de pago por otro usuario.");
                    } else {
                        throw new RuntimeException("El simulador seleccionado ya está reservado en ese horario.");
                    }
                }
            }
        }

        // 3. ACTUALIZAR LA RESERVA
        reserva.setFechaTurnoInicio(nuevaFecha);

        List<DetalleReserva> nuevosDetalles = new ArrayList<>();
        BigDecimal precioBase = reserva.getDetalles().get(0).getPrecioUnitario(); // Mantenemos precio original

        for (Long idButaca : nuevasButacasIds) {
            DetalleReserva det = new DetalleReserva();

            // Buscamos la entidad Butaca real para asegurar integridad
            Butaca b = butacaRepository.findById(idButaca)
                    .orElseThrow(() -> new RuntimeException("Butaca no encontrada ID: " + idButaca));

            det.setButaca(b);
            det.setPrecioUnitario(precioBase);
            det.setReserva(reserva);
            nuevosDetalles.add(det);
        }

        reserva.getDetalles().clear();
        reserva.getDetalles().addAll(nuevosDetalles);

        return reservaRepository.save(reserva);
    }
}