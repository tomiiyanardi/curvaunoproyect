package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Canje;
import com.curvauno.curvaunoproyect.entities.ItemMercado;
import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import com.curvauno.curvaunoproyect.repositories.CanjeRepository;
import com.curvauno.curvaunoproyect.repositories.ItemMercadoRepository;
import com.curvauno.curvaunoproyect.repositories.ReservaRepository;
import com.curvauno.curvaunoproyect.repositories.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MercadoService {
    public static final int SELLOS_PASAPORTE = 6;
    private static final List<EstadoReserva> ESTADOS_FUTUROS =
            List.of(EstadoReserva.PENDIENTE_PAGO, EstadoReserva.CONFIRMADA_SENA);
    private final ItemMercadoRepository items;
    private final CanjeRepository canjes;
    private final UsuarioRepository usuarios;
    private final ReservaRepository reservas;
    private final NotificacionAdminService avisos;
    private final ConfiguracionService configuracion;

    public record DatosItem(String nombre, String descripcion, String imagen, int puntos,
                            Integer stock, boolean activo, Long version) {}
    public record Saldo(int puntos, int sellos, int puntosPorButaca, List<Canje> canjes) {}

    public List<ItemMercado> catalogo(boolean admin) {
        return items.findAll(Sort.by("id")).stream()
                .filter(item -> !item.isDeleted() && (admin || item.isActivo())).toList();
    }

    public Saldo estado(Long usuarioId) {
        Usuario usuario = usuarios.findById(usuarioId).orElseThrow(MercadoService::noEncontrado);
        return new Saldo(saldo(usuario.getPuntos()), saldo(usuario.getSellos()), configuracion.puntosPorButaca(),
                canjes.findByUsuarioIdOrderByIdDesc(usuarioId));
    }

    @Transactional
    public ItemMercado guardar(Long id, DatosItem datos, boolean pasaporte) {
        ItemMercado item;
        if (id != null) {
            item = items.bloquear(id).filter(i -> !i.isPasaporte()).orElseThrow(MercadoService::noEncontrado);
        } else if (pasaporte) {
            item = items.findByTipoEspecial("PASAPORTE").flatMap(i -> items.bloquear(i.getId()))
                    .orElseGet(ItemMercado::new);
            item.setTipoEspecial("PASAPORTE");
        } else {
            item = new ItemMercado();
        }
        if (!Objects.equals(datos.version(), item.getVersion())) throw conflicto("El ítem cambió. Actualizá el catálogo.");
        if (datos.nombre() == null || datos.nombre().isBlank() || datos.nombre().strip().length() > 120) {
            throw invalido("Ingresá un nombre de hasta 120 caracteres.");
        }
        if ((!pasaporte && datos.puntos() <= 0) || (datos.stock() != null && datos.stock() < 0)) {
            throw invalido("Ingresá un costo positivo y un stock válido.");
        }
        String descripcion = datos.descripcion() == null ? "" : datos.descripcion().strip();
        if (descripcion.length() > 1000) throw invalido("La descripción supera los 1.000 caracteres.");
        item.setNombre(datos.nombre().strip());
        item.setDescripcion(descripcion);
        item.setImagen(imagenValida(datos.imagen()));
        item.setPuntos(pasaporte ? 0 : datos.puntos());
        item.setStock(datos.stock());
        item.setActivo(datos.activo());
        return items.saveAndFlush(item);
    }

    @Transactional
    public Canje comprar(Long usuarioId, Long itemId, Long version, UUID operacion) {
        if (operacion == null || version == null) throw invalido("Faltan datos del canje.");
        Usuario usuario = usuarios.bloquear(usuarioId).orElseThrow(MercadoService::noEncontrado);
        var anterior = canjes.findByUsuarioIdAndOperacion(usuarioId, operacion);
        if (anterior.isPresent()) return anterior.get();

        ItemMercado item = items.bloquear(itemId).orElseThrow(MercadoService::noEncontrado);
        if (!item.isActivo() || item.isDeleted() || !Objects.equals(version, item.getVersion())) {
            throw conflicto("El premio cambió. Revisá el catálogo antes de volver a canjear.");
        }
        if (Integer.valueOf(0).equals(item.getStock())) throw conflicto("El premio está agotado.");
        int puntos = saldo(usuario.getPuntos());
        int sellos = saldo(usuario.getSellos());
        int sellosCosto = item.isPasaporte() ? SELLOS_PASAPORTE : 0;
        if (puntos < item.getPuntos() || sellos < sellosCosto) throw conflicto("No tenés saldo suficiente.");
        usuario.setPuntos(puntos - item.getPuntos());
        usuario.setSellos(sellos - sellosCosto);
        if (item.getStock() != null) item.setStock(item.getStock() - 1);

        Canje canje = new Canje();
        canje.setUsuarioId(usuarioId);
        canje.setOperacion(operacion);
        canje.setItem(item.getNombre());
        canje.setPuntos(item.getPuntos());
        canje.setSellos(sellosCosto);
        canjes.save(canje);
        asignarSiguienteReserva(usuarioId);
        avisos.crear(item.isPasaporte() ? "PASAPORTE" : "COMPRA", canje.getId(),
                "Canje #" + canje.getId() + " · " + item.getNombre() + referenciaReserva(canje.getReservaId()));
        return canje;
    }

    public void asignarSiguienteReserva(Long usuarioId) {
        List<Canje> pendientes = canjes.findByUsuarioIdAndEntregadoEnIsNull(usuarioId);
        if (pendientes.isEmpty()) return;
        LocalDateTime ahora = LocalDateTime.now(PromocionService.ZONA);
        Long siguiente = reservas
                .findFirstByUsuarioIdAndEstadoInAndFechaTurnoInicioAfterAndDeletedFalseOrderByFechaTurnoInicioAscIdAsc(
                        usuarioId, ESTADOS_FUTUROS, ahora)
                .map(Reserva::getId).orElse(null);
        for (Canje canje : pendientes) {
            if (canje.getReservaId() != null) {
                var asignada = reservas.findById(canje.getReservaId());
                if (asignada.filter(r -> !r.isDeleted() && (r.getEstado() == EstadoReserva.COMPLETADA
                        || (r.getEstado() == EstadoReserva.CONFIRMADA_SENA
                        && !r.getFechaTurnoInicio().isAfter(ahora)))).isPresent()) continue;
            }
            canje.setReservaId(siguiente);
        }
    }

    public List<Canje> paraReservas(List<Long> ids) {
        return ids.isEmpty() ? List.of() : canjes.findByReservaIdIn(ids);
    }

    @Transactional
    public Canje entregar(Long id) {
        Long usuarioId = canjes.buscarTitular(id).orElseThrow(MercadoService::noEncontrado);
        usuarios.bloquear(usuarioId).orElseThrow(MercadoService::noEncontrado);
        Canje canje = canjes.findById(id).orElseThrow(MercadoService::noEncontrado);
        if (canje.getEntregadoEn() != null) return canje;
        Reserva reserva = canje.getReservaId() == null ? null : reservas.findById(canje.getReservaId()).orElse(null);
        if (reserva == null || (reserva.getEstado() != EstadoReserva.CONFIRMADA_SENA
                && reserva.getEstado() != EstadoReserva.COMPLETADA)) {
            throw conflicto("Confirmá la reserva antes de registrar la entrega.");
        }
        canje.setEntregadoEn(Instant.now());
        return canje;
    }

    private static String referenciaReserva(Long id) {
        return id == null ? " · Espera la próxima reserva" : " · Reserva #" + id;
    }

    private static int saldo(Integer valor) {
        return valor == null ? 0 : valor;
    }

    private static String imagenValida(String valor) {
        if (valor == null || valor.isBlank()) return null;
        String imagen = valor.strip();
        if (imagen.length() <= 700_000) {
            try {
                if (imagen.startsWith("https://") && imagen.length() <= 2048) {
                    URI uri = URI.create(imagen);
                    if (uri.getHost() != null && uri.getUserInfo() == null) return imagen;
                }
                int inicio = imagen.indexOf(',');
                if (inicio > 0 && List.of("data:image/jpeg;base64", "data:image/png;base64", "data:image/webp;base64")
                        .contains(imagen.substring(0, inicio)) && Base64.getDecoder().decode(imagen.substring(inicio + 1)).length > 0) {
                    return imagen;
                }
            } catch (IllegalArgumentException ex) {
                throw invalido("La imagen no tiene un formato válido.");
            }
        }
        throw invalido("Usá una imagen JPEG, PNG o WebP de hasta 500 KB, o un enlace HTTPS.");
    }

    private static ResponseStatusException noEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    private static ResponseStatusException conflicto(String mensaje) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }

    private static ResponseStatusException invalido(String mensaje) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }
}
