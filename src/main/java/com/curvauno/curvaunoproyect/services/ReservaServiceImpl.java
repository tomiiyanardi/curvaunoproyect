package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.dtos.ReservaRequest;
import com.curvauno.curvaunoproyect.entities.*;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import com.curvauno.curvaunoproyect.enums.Rol;
import com.curvauno.curvaunoproyect.enums.TipoReserva;
import com.curvauno.curvaunoproyect.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
    @Autowired
    private ConfiguracionRepository configuracionRepository;
    @Autowired
    private ConfiguracionService configuracionService;
    @Autowired
    private AvisosReservaService avisosReserva;
    @Autowired
    private MercadoService mercadoService;
    @Autowired
    private PromocionService promocionService;
    @Autowired
    private NotificacionAdminService notificaciones;

    public ReservaServiceImpl(BaseRepository<Reserva, Long> baseRepository) {
        super(baseRepository);
    }

    @Override
    @Transactional
    public Reserva crearReservaDesdeRequest(ReservaRequest request) throws Exception {

        if (request.getUsuario() == null || request.getUsuario().getId() == null) {
            throw new Exception("El usuario es obligatorio");
        }

        if (request.getFechaTurnoInicio() == null || request.getDuracionHoras() == null
                || request.getDuracionHoras() <= 0 || request.getDetalles() == null || request.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("Seleccioná un turno, una duración y al menos un simulador.");
        }

        Usuario usuario = usuarioRepository.bloquear(request.getUsuario().getId())
                .orElseThrow(() -> new Exception("Usuario no encontrado ID: " + request.getUsuario().getId()));

        boolean esAdmin = usuario.getRol() == Rol.ADMIN;

        // =========================================================
        // 🛡️ INICIO ESCUDO ANTI-SPAM (Solo afecta a Pilotos)
        // =========================================================
        if (!esAdmin) {

            // REGLA 1: Máximo 2 reservas pendientes de pago
            List<Reserva> pendientes = reservaRepository.findByUsuarioIdAndEstado(usuario.getId(), EstadoReserva.PENDIENTE_PAGO);
            if (pendientes.size() >= 3) {
                throw new Exception("ANTI-SPAM: Ya tienes 3 reservas pendientes de pago. Envía el comprobante por WhatsApp para que sean aprobadas antes de hacer nuevas reservas.");
            }

            // REGLA 2: Tiempo de espera entre reservas
            java.util.Optional<Reserva> ultimaReserva = reservaRepository.findFirstByUsuarioIdOrderByFechaCreacionDesc(usuario.getId());
            if (ultimaReserva.isPresent()) {
                LocalDateTime limiteTiempo = ultimaReserva.get().getFechaCreacion().plusMinutes(10);
                if (LocalDateTime.now().isBefore(limiteTiempo)) {
                    long minutosRestantes = java.time.temporal.ChronoUnit.MINUTES.between(LocalDateTime.now(), limiteTiempo);
                    throw new Exception("ANTI-SPAM: Por seguridad, debes esperar " + (minutosRestantes + 1) + " minuto/s para hacer otra reserva.");
                }
            }
        }
        // =========================================================
        // FIN ESCUDO ANTI-SPAM
        // =========================================================

        Reserva nuevaReserva = new Reserva();
        nuevaReserva.setFechaTurnoInicio(request.getFechaTurnoInicio());
        nuevaReserva.setDuracionHoras(request.getDuracionHoras());
        nuevaReserva.setUsuario(usuario);
        nuevaReserva.setTipo(TipoReserva.INDIVIDUAL_O_MEZCLADA);
        nuevaReserva.setFechaCreacion(LocalDateTime.now());
        nuevaReserva.setReprogramada(false);

        nuevaReserva.setEstado(esAdmin ? EstadoReserva.CONFIRMADA_SENA : EstadoReserva.PENDIENTE_PAGO);

        // Traer precios desde BD
        BigDecimal precioBase = BigDecimal.ZERO;
        BigDecimal seniaBase = BigDecimal.ZERO;
        BigDecimal precioVip = BigDecimal.ZERO;
        BigDecimal seniaVip = BigDecimal.ZERO;

        if (!esAdmin) {
            Configuracion config = configuracionRepository.findFirstByOrderByIdAsc()
                    .orElseThrow(() -> new Exception("Configuración de precios no encontrada."));
            precioBase = config.getPrecioPorHoraBase();
            seniaBase = config.getMontoSeniaPorButaca();
            precioVip = config.getPrecioPorHoraVip() != null ? config.getPrecioPorHoraVip() : precioBase;
            seniaVip = config.getMontoSeniaVip() != null ? config.getMontoSeniaVip() : seniaBase;
        }

        List<DetalleReserva> detallesReales = new ArrayList<>();
        BigDecimal totalCalculado = BigDecimal.ZERO;
        BigDecimal seniaCalculada = BigDecimal.ZERO;

        if (request.getDetalles() != null) {
            for (ReservaRequest.DetalleRequestDto detDto : request.getDetalles()) {

                if (detDto.getButaca() == null || detDto.getButaca().getId() == null) {
                    throw new Exception("Id de butaca inválido en el detalle");
                }

                Butaca butaca = butacaRepository.findById(detDto.getButaca().getId())
                        .orElseThrow(() -> new Exception("Butaca no encontrada ID: " + detDto.getButaca().getId()));

                DetalleReserva detalle = new DetalleReserva();
                detalle.setButaca(butaca);

                // VERIFICAMOS SI LA BUTACA ES VIP
                boolean esButacaVip = butaca.getEsVip() != null && butaca.getEsVip();

                // Aplicamos el precio que corresponda
                BigDecimal precioAAplicar = esButacaVip ? precioVip : precioBase;
                BigDecimal seniaAAplicar = esButacaVip ? seniaVip : seniaBase;

                BigDecimal precioFinal = esAdmin ? BigDecimal.ZERO : precioAAplicar.multiply(new BigDecimal(request.getDuracionHoras()));
                detalle.setPrecioUnitario(precioFinal);

                totalCalculado = totalCalculado.add(precioFinal);
                seniaCalculada = seniaCalculada.add(esAdmin ? BigDecimal.ZERO : seniaAAplicar);

                detallesReales.add(detalle);
            }
        }

        nuevaReserva.setDetalles(detallesReales);
        var promo = esAdmin ? java.util.Optional.<Promocion>empty()
                : promocionService.paraTurno(request.getFechaTurnoInicio().toLocalDate());
        if (request.getPromocionId() != null && promo.filter(p -> p.getId().equals(request.getPromocionId())).isEmpty()) {
            throw new IllegalArgumentException("La promoción cambió. Actualizá la página para revisar el nuevo precio.");
        }
        if (promo.isPresent()) {
            Long promocionId = promo.get().getId();
            if (!promocionService.acepto(usuario.getId(), promocionId)) {
                throw new IllegalArgumentException("Aceptá los términos de la promoción antes de reservar.");
            }
            BigDecimal totalConDescuento = BigDecimal.ZERO;
            for (DetalleReserva detalle : detallesReales) {
                BigDecimal precio = detalle.getPrecioUnitario().multiply(new BigDecimal("0.85"))
                        .setScale(2, RoundingMode.HALF_UP);
                detalle.setPrecioUnitario(precio);
                totalConDescuento = totalConDescuento.add(precio);
            }
            nuevaReserva.setPromocionId(promocionId);
            nuevaReserva.setDescuentoPromocion(totalCalculado.subtract(totalConDescuento));
            totalCalculado = totalConDescuento;
            seniaCalculada = seniaCalculada.min(totalCalculado);
        }
        nuevaReserva.setPrecioTotalPactado(totalCalculado);
        nuevaReserva.setMontoSeniaPactado(seniaCalculada);

        Reserva reservaGuardada = this.save(nuevaReserva);
        mercadoService.asignarSiguienteReserva(usuario.getId());
        int canjesVinculados = mercadoService.paraReservas(List.of(reservaGuardada.getId())).size();
        notificaciones.crear("RESERVA", reservaGuardada.getId(), "Nueva reserva #" + reservaGuardada.getId()
                + " · " + reservaGuardada.getFechaTurnoInicio().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                + (canjesVinculados > 0 ? " · Canjes para entregar: " + canjesVinculados : ""));

        if (!esAdmin) {
            avisosReserva.nuevaReserva(reservaGuardada, canjesVinculados);
        }

        return reservaGuardada;
    }

    @Override
    @Transactional
    public Reserva save(Reserva reserva) {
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

                        LocalDateTime inicioExistente = existente.getFechaTurnoInicio();
                        LocalDateTime finExistente = inicioExistente.plusHours(existente.getDuracionHoras());

                        boolean haySolapamiento = inicioSolicitado.isBefore(finExistente) && inicioExistente.isBefore(finSolicitado);

                        if (haySolapamiento) {
                            throw new RuntimeException("CONFLICTO: La Butaca " + detalleNuevo.getButaca().getNombre() + " ya está ocupada o en proceso de reserva en ese horario.");
                        }
                    }
                }
            }
            return super.save(reserva);

        } catch (Exception e) {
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
        Reserva reserva = bloquearTitularYBuscar(idReserva);
        if (reserva.isReprogramada() && reserva.getUsuario().getId().equals(idUsuario)
                && reserva.getUsuario().getRol() != Rol.ADMIN) {
            throw new IllegalArgumentException("Ya utilizaste tu cambio de fecha.");
        }

        if (reserva.getFechaTurnoInicio().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("No se pueden modificar reservas pasadas");
        }

        if (reserva.getEstado() == EstadoReserva.CANCELADA || reserva.getEstado() == EstadoReserva.COMPLETADA) {
            throw new RuntimeException("No se puede modificar una reserva cancelada o completada.");
        }

        if (nuevasButacasIds.size() != reserva.getDetalles().size()) {
            throw new RuntimeException("Debes seleccionar la misma cantidad de simuladores (" + reserva.getDetalles().size() + ")");
        }

        for (Long idButaca : nuevasButacasIds) {
            List<Reserva> conflictos = reservaRepository.findByDetalles_Butaca_IdAndEstadoNot(idButaca, EstadoReserva.CANCELADA);

            for (Reserva conflicto : conflictos) {
                if (conflicto.getId().equals(idReserva)) continue;

                LocalDateTime inicio = conflicto.getFechaTurnoInicio();
                LocalDateTime fin = inicio.plusHours(conflicto.getDuracionHoras());
                LocalDateTime nuevoFin = nuevaFecha.plusHours(reserva.getDuracionHoras());

                boolean choca = nuevaFecha.isBefore(fin) && inicio.isBefore(nuevoFin);

                if (choca) {
                    throw new RuntimeException("El simulador seleccionado ya está ocupado en ese horario.");
                }
            }
        }

        reserva.setFechaTurnoInicio(nuevaFecha);
        reserva.setReprogramada(true);

        List<DetalleReserva> nuevosDetalles = new ArrayList<>();
        for (int i = 0; i < nuevasButacasIds.size(); i++) {
            Long idButaca = nuevasButacasIds.get(i);
            DetalleReserva det = new DetalleReserva();

            Butaca b = butacaRepository.findById(idButaca)
                    .orElseThrow(() -> new RuntimeException("Butaca no encontrada ID: " + idButaca));

            det.setButaca(b);
            det.setPrecioUnitario(reserva.getDetalles().get(i).getPrecioUnitario());
            det.setReserva(reserva);
            nuevosDetalles.add(det);
        }

        reserva.getDetalles().clear();
        reserva.getDetalles().addAll(nuevosDetalles);

        Reserva actualizada = reservaRepository.save(reserva);
        mercadoService.asignarSiguienteReserva(reserva.getUsuario().getId());
        notificaciones.crear("RESERVA", idReserva, "Reserva #" + idReserva + " reprogramada.");
        return actualizada;
    }

    // =========================================================
    // 🏆 NUEVO: CONFIRMAR RESERVA Y OTORGAR PUNTOS/SELLOS
    // =========================================================
    @Transactional
    public Reserva confirmarReserva(Long idReserva) throws Exception {
        Reserva reserva = bloquearTitularYBuscar(idReserva);

        // Verificamos que la reserva esté pendiente antes de confirmar
        if (reserva.getEstado() == EstadoReserva.PENDIENTE_PAGO) {
            reserva.setEstado(EstadoReserva.CONFIRMADA_SENA);

            Usuario usuario = reserva.getUsuario();

            // 1. Asignar el valor vigente por cada butaca al confirmar.
            int cantidadButacas = reserva.getDetalles().size();
            int puntosActuales = usuario.getPuntos() != null ? usuario.getPuntos() : 0;
            int puntosOtorgados = Math.multiplyExact(cantidadButacas, configuracionService.puntosPorButaca());
            usuario.setPuntos(Math.addExact(puntosActuales, puntosOtorgados));

            // 2. Asignar 1 sello por la reserva en general
            int sellosActuales = usuario.getSellos() != null ? usuario.getSellos() : 0;
            usuario.setSellos(sellosActuales + 1);

            // Guardamos el usuario con sus nuevas estadísticas
            usuarioRepository.save(usuario);
        } else {
            throw new Exception("La reserva no se encuentra en estado Pendiente de Pago.");
        }

        Reserva confirmada = reservaRepository.save(reserva);
        avisosReserva.reservaConfirmada(confirmada);
        return confirmada;
    }

    @Override
    @Transactional
    public Reserva cancelarReserva(Long idReserva) {
        Reserva reserva = bloquearTitularYBuscar(idReserva);
        EstadoReserva estadoAnterior = reserva.getEstado();
        if (estadoAnterior == EstadoReserva.CANCELADA || estadoAnterior == EstadoReserva.COMPLETADA) {
            return reserva;
        }
        reserva.setEstado(EstadoReserva.CANCELADA);
        mercadoService.asignarSiguienteReserva(reserva.getUsuario().getId());
        notificaciones.crear("RESERVA", idReserva, "Reserva #" + idReserva + " cancelada.");
        avisosReserva.reservaCancelada(reserva, estadoAnterior);
        return reserva;
    }

    @Override
    @Transactional
    public void completarReservaVencida(Long idReserva) {
        Reserva reserva = bloquearTitularYBuscar(idReserva);
        if (reserva.getEstado() == EstadoReserva.CONFIRMADA_SENA && reserva.getFechaTurnoInicio()
                .plusHours(reserva.getDuracionHoras()).isBefore(LocalDateTime.now(PromocionService.ZONA))) {
            reserva.setEstado(EstadoReserva.COMPLETADA);
        }
    }

    private Reserva bloquearTitularYBuscar(Long idReserva) {
        Long titular = reservaRepository.buscarTitular(idReserva)
                .orElseThrow(() -> new java.util.NoSuchElementException("Reserva no encontrada."));
        usuarioRepository.bloquear(titular)
                .orElseThrow(() -> new java.util.NoSuchElementException("Usuario no encontrado."));
        return reservaRepository.findById(idReserva)
                .orElseThrow(() -> new java.util.NoSuchElementException("Reserva no encontrada."));
    }
}
