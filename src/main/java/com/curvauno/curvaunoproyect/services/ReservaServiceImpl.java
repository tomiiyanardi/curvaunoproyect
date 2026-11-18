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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class ReservaServiceImpl extends BaseServiceImpl<Reserva, Long> implements ReservaService {

    private static final Logger log = LoggerFactory.getLogger(ReservaServiceImpl.class);

    @Autowired
    private ReservaRepository reservaRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private ButacaRepository butacaRepository;
    @Autowired
    private ConfiguracionRepository configuracionRepository;
    @Autowired
    private EmailService emailService;

    public ReservaServiceImpl(BaseRepository<Reserva, Long> baseRepository) {
        super(baseRepository);
    }

    @Override
    @Transactional
    public Reserva crearReservaDesdeRequest(ReservaRequest request) throws Exception {

        if (request.getUsuario() == null || request.getUsuario().getId() == null) {
            throw new Exception("El usuario es obligatorio");
        }

        Usuario usuario = usuarioRepository.findById(request.getUsuario().getId())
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
            Configuracion config = configuracionRepository.findAll().stream().findFirst()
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
        nuevaReserva.setPrecioTotalPactado(totalCalculado);
        nuevaReserva.setMontoSeniaPactado(seniaCalculada);

        Reserva reservaGuardada = this.save(nuevaReserva);

        // Solo notificar al admin si la reserva la hizo un piloto (no el admin mismo)
        if (!esAdmin) {
            String nombrePiloto = (usuario.getNombre() != null) ? usuario.getNombre() : "Usuario";
            String emailPiloto = (usuario.getEmail() != null) ? usuario.getEmail() : "";
            String fechaTurno = (reservaGuardada.getFechaTurnoInicio() != null)
                    ? reservaGuardada.getFechaTurnoInicio().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                    : "";
            String butacas = detallesReales.stream()
                    .filter(d -> d.getButaca() != null && d.getButaca().getNombre() != null)
                    .map(d -> d.getButaca().getNombre())
                    .collect(Collectors.joining(", "));
            BigDecimal montoSenia = reservaGuardada.getMontoSeniaPactado() != null
                    ? reservaGuardada.getMontoSeniaPactado()
                    : BigDecimal.ZERO;

            log.info(">>> Disparando notificación por email para reserva ID: {} (Piloto: {})",
                    reservaGuardada.getId(), emailPiloto);

            java.util.concurrent.CompletableFuture.runAsync(() -> {
                try {
                    emailService.notificarNuevaReservaAdmin(nombrePiloto, emailPiloto, fechaTurno, butacas, montoSenia);
                } catch (Exception e) {
                    log.error("Error asíncrono ejecutando notificación de reserva por email: ", e);
                }
            });
        } else {
            log.info(">>> Reserva ID: {} creada por ADMIN — se omite notificación por email.", reservaGuardada.getId());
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
        Reserva reserva = reservaRepository.findById(idReserva)
                .orElseThrow(() -> new RuntimeException("Reserva no encontrada"));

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
        BigDecimal precioBase = reserva.getDetalles().get(0).getPrecioUnitario();

        for (Long idButaca : nuevasButacasIds) {
            DetalleReserva det = new DetalleReserva();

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

    // =========================================================
    // 🏆 NUEVO: CONFIRMAR RESERVA Y OTORGAR PUNTOS/SELLOS
    // =========================================================
    @Transactional
    public Reserva confirmarReserva(Long idReserva) throws Exception {
        Reserva reserva = reservaRepository.findById(idReserva)
                .orElseThrow(() -> new Exception("Reserva no encontrada"));

        // Verificamos que la reserva esté pendiente antes de confirmar
        if (reserva.getEstado() == EstadoReserva.PENDIENTE_PAGO) {
            reserva.setEstado(EstadoReserva.CONFIRMADA_SENA);

            Usuario usuario = reserva.getUsuario();

            // 1. Asignar 15 puntos por cada butaca reservada
            int cantidadButacas = reserva.getDetalles().size();
            int puntosActuales = usuario.getPuntos() != null ? usuario.getPuntos() : 0;
            usuario.setPuntos(puntosActuales + (cantidadButacas * 15));

            // 2. Asignar 1 sello por la reserva en general
            int sellosActuales = usuario.getSellos() != null ? usuario.getSellos() : 0;
            usuario.setSellos(sellosActuales + 1);

            // Guardamos el usuario con sus nuevas estadísticas
            usuarioRepository.save(usuario);
        } else {
            throw new Exception("La reserva no se encuentra en estado Pendiente de Pago.");
        }

        return reservaRepository.save(reserva);
    }
}