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

    @Transactional
    public Reserva crearReservaDesdeRequest(ReservaRequest request) throws Exception {

        // 1. Validar y Buscar Usuario (Usando Long)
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
        nuevaReserva.setTipo(TipoReserva.INDIVIDUAL_O_MEZCLADA); // Ajustado a tu Enum del diagrama
        nuevaReserva.setFechaCreacion(LocalDateTime.now());

        // 3. Procesar Detalles
        List<DetalleReserva> detallesReales = new ArrayList<>();
        BigDecimal totalCalculado = BigDecimal.ZERO;

        if (request.getDetalles() != null) {
            // Aquí iteramos sobre la clase estática del DTO
            for (ReservaRequest.DetalleRequestDto detDto : request.getDetalles()) {

                // Validar que venga la butaca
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

        // 4. Guardar (Usando el save que valida conflictos)
        return this.save(nuevaReserva);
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

                    // CORRECCIÓN: Usamos Long aquí para coincidir con tu diagrama
                    Long butacaId = detalleNuevo.getButaca().getId();

                    // Buscamos reservas existentes que no estén canceladas
                    List<Reserva> reservasExistentes = reservaRepository.findByDetalles_Butaca_IdAndEstadoNot(butacaId, EstadoReserva.CANCELADA);

                    for (Reserva existente : reservasExistentes) {

                        // Si estamos editando la misma reserva, saltar
                        if (existente.getId() != null && existente.getId().equals(reserva.getId())) {
                            continue;
                        }

                        // Lógica de 5 minutos para PENDIENTE_PAGO
                        if (existente.getEstado() == EstadoReserva.PENDIENTE_PAGO) {
                            LocalDateTime fechaRef = existente.getFechaCreacion();
                            long minutosPasados = ChronoUnit.MINUTES.between(fechaRef, LocalDateTime.now());

                            if (minutosPasados >= 5) {
                                continue; // Expiró, el lugar está libre
                            }
                        }

                        // Verificar solapamiento de horarios
                        LocalDateTime inicioExistente = existente.getFechaTurnoInicio();
                        LocalDateTime finExistente = inicioExistente.plusHours(existente.getDuracionHoras());

                        boolean haySolapamiento = inicioSolicitado.isBefore(finExistente) && inicioExistente.isBefore(finSolicitado);

                        if (haySolapamiento) {
                            throw new Exception("CONFLICTO: La Butaca " + detalleNuevo.getButaca().getNombre() + " ya está ocupada en ese horario.");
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
        if (!reserva.getUsuario().getId().equals(idUsuario)) {
            throw new RuntimeException("No tienes permiso para modificar esta reserva");
        }
        if (reserva.getFechaTurnoInicio().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("No se pueden modificar reservas pasadas");
        }
        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new RuntimeException("No se puede modificar una reserva cancelada");
        }

        // Validar que la cantidad de butacas nuevas sea igual a la original (no cobramos diferencia de precio por ahora)
        if (nuevasButacasIds.size() != reserva.getDetalles().size()) {
            throw new RuntimeException("Debes seleccionar la misma cantidad de simuladores (" + reserva.getDetalles().size() + ")");
        }

        // 2. VALIDAR DISPONIBILIDAD DE LAS NUEVAS BUTACAS EN EL NUEVO HORARIO
        for (Long idButaca : nuevasButacasIds) {
            List<Reserva> conflictos = reservaRepository.findByDetalles_Butaca_IdAndEstadoNot(idButaca, EstadoReserva.CANCELADA);

            for (Reserva conflicto : conflictos) {
                // Si es la misma reserva (aunque cambiemos butacas, verificamos por ID para no chocar con nosotros mismos si mantenemos la misma)
                if (conflicto.getId().equals(idReserva)) continue;

                LocalDateTime inicio = conflicto.getFechaTurnoInicio();
                LocalDateTime fin = inicio.plusHours(conflicto.getDuracionHoras());
                LocalDateTime nuevoFin = nuevaFecha.plusHours(reserva.getDuracionHoras());

                boolean choca = nuevaFecha.isBefore(fin) && inicio.isBefore(nuevoFin);

                // AQUÍ ESTA LA CLAVE: Si choca y está "PENDIENTE_PAGO" hace menos de 5 min, también rebota
                if (choca) {
                    if (conflicto.getEstado() == EstadoReserva.PENDIENTE_PAGO) {
                        long minutos = java.time.temporal.ChronoUnit.MINUTES.between(conflicto.getFechaCreacion(), LocalDateTime.now());
                        if (minutos < 5) throw new RuntimeException("El simulador seleccionado está en proceso de pago por otro usuario.");
                    } else {
                        throw new RuntimeException("El simulador seleccionado ya está reservado en ese horario.");
                    }
                }
            }
        }

        // 3. ACTUALIZAR LA RESERVA
        reserva.setFechaTurnoInicio(nuevaFecha);

        // Actualizamos los detalles con las nuevas butacas
        // Borramos los detalles viejos en memoria y cargamos los nuevos (JPA manejará el update)
        // Nota: Esto asume que tienes CascadeType.ALL en la relación detalles
        List<com.curvauno.curvaunoproyect.entities.DetalleReserva> nuevosDetalles = new java.util.ArrayList<>();

        for (Long idButaca : nuevasButacasIds) {
            com.curvauno.curvaunoproyect.entities.DetalleReserva det = new com.curvauno.curvaunoproyect.entities.DetalleReserva();
            com.curvauno.curvaunoproyect.entities.Butaca b = new com.curvauno.curvaunoproyect.entities.Butaca();
            b.setId(idButaca);

            det.setButaca(b);
            det.setPrecioUnitario(reserva.getDetalles().get(0).getPrecioUnitario()); // Mantenemos precio original
            det.setReserva(reserva);
            nuevosDetalles.add(det);
        }

        // Limpiamos la lista actual y agregamos los nuevos (para que Hibernate entienda que cambiaron)
        reserva.getDetalles().clear();
        reserva.getDetalles().addAll(nuevosDetalles);

        return reservaRepository.save(reserva);
    }
}