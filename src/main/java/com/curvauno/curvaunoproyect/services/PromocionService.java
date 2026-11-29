package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Consentimiento;
import com.curvauno.curvaunoproyect.entities.Promocion;
import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.repositories.ConsentimientoRepository;
import com.curvauno.curvaunoproyect.repositories.PromocionRepository;
import com.curvauno.curvaunoproyect.repositories.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PromocionService {
    public static final ZoneId ZONA = ZoneId.of("America/Argentina/Mendoza");
    private static final String TERMINOS = "TERMINOS_PROMOCION";
    private static final String MARKETING = "PROMOCIONES_EMAIL";
    private final PromocionRepository promociones;
    private final ConsentimientoRepository consentimientos;
    private final UsuarioRepository usuarios;

    public record Datos(LocalDate desde, LocalDate hasta, String razonSocial, String cuit,
                        String domicilio, String contacto, String condiciones, String privacidad) {}

    public Optional<Promocion> activa() {
        LocalDate hoy = LocalDate.now(ZONA);
        return promociones.findFirstByDesdeLessThanEqualAndHastaGreaterThanEqualOrderByIdDesc(hoy, hoy);
    }

    public Optional<Promocion> ultima() {
        return promociones.findFirstByOrderByIdDesc();
    }

    @Transactional
    public Promocion publicar(Datos datos) {
        LocalDate hoy = LocalDate.now(ZONA);
        if (datos.desde() == null || datos.hasta() == null || datos.hasta().isBefore(datos.desde())
                || datos.hasta().isBefore(hoy)) {
            throw error("Ingresá una vigencia válida.");
        }
        Promocion promo = new Promocion();
        promo.setDesde(datos.desde());
        promo.setHasta(datos.hasta());
        promo.setRazonSocial(requerido(datos.razonSocial(), 200, "razón social"));
        promo.setCuit(requerido(datos.cuit(), 20, "CUIT"));
        if (!promo.getCuit().replace("-", "").matches("[0-9]{11}")) {
            throw error("Ingresá un CUIT de 11 dígitos.");
        }
        promo.setDomicilio(requerido(datos.domicilio(), 250, "domicilio"));
        promo.setContacto(requerido(datos.contacto(), 250, "correo de privacidad"));
        if (!promo.getContacto().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw error("Ingresá un correo de privacidad válido.");
        }
        promo.setCondiciones(opcional(datos.condiciones(), 6000));
        promo.setPrivacidad(requerido(datos.privacidad(), 2000, "información de privacidad"));
        return promociones.save(promo);
    }

    public Optional<Promocion> paraTurno(LocalDate turno) {
        return activa().filter(promo -> turno != null && turno.getDayOfWeek().getValue() <= 4
                && !turno.isBefore(promo.getDesde()) && !turno.isAfter(promo.getHasta()));
    }

    public boolean acepto(Long usuarioId, Long promocionId) {
        return consentimientos.existsByUsuarioIdAndPromocionIdAndFinalidad(usuarioId, promocionId, TERMINOS);
    }

    public boolean marketing(Long usuarioId) {
        String correo = usuarios.findById(usuarioId).map(Usuario::getEmail).orElse("");
        return consentimientos.findFirstByUsuarioIdAndFinalidadOrderByIdDesc(usuarioId, MARKETING)
                .filter(c -> correo.equalsIgnoreCase(c.getEmailAceptado())).map(Consentimiento::isAceptado).orElse(false);
    }

    @Transactional
    public void aceptar(Long usuarioId, Long promocionId, boolean recibirPromociones) {
        Usuario usuario = bloquearUsuario(usuarioId);
        Promocion promo = activa().filter(p -> p.getId().equals(promocionId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "La promoción cambió. Volvé a cargar los términos."));
        if (!acepto(usuarioId, promo.getId())) guardar(usuarioId, promo.getId(), TERMINOS, usuario.getEmail(), true);
        if (recibirPromociones && !marketing(usuarioId)) guardar(usuarioId, promo.getId(), MARKETING, usuario.getEmail(), true);
    }

    @Transactional
    public void retirarMarketing(Long usuarioId) {
        bloquearUsuario(usuarioId);
        consentimientos.findFirstByUsuarioIdAndFinalidadOrderByIdDesc(usuarioId, MARKETING)
                .filter(Consentimiento::isAceptado)
                .ifPresent(c -> guardar(usuarioId, c.getPromocionId(), MARKETING, c.getEmailAceptado(), false));
    }

    public List<String> correosSuscriptos() {
        Set<Long> vistos = new HashSet<>();
        Map<Long, String> autorizados = consentimientos.findByFinalidadOrderByIdDesc(MARKETING).stream()
                .filter(c -> vistos.add(c.getUsuarioId()))
                .filter(c -> c.isAceptado() && c.getEmailAceptado() != null)
                .collect(java.util.stream.Collectors.toMap(Consentimiento::getUsuarioId, Consentimiento::getEmailAceptado));
        return usuarios.findAllById(autorizados.keySet()).stream()
                .filter(usuario -> !usuario.isDeleted())
                .filter(usuario -> usuario.getEmail().equalsIgnoreCase(autorizados.get(usuario.getId())))
                .map(Usuario::getEmail).distinct().sorted().toList();
    }

    public List<Consentimiento> aceptaciones(Long version) {
        return consentimientos.findByPromocionIdAndFinalidadOrderByIdDesc(version, TERMINOS);
    }

    private Usuario bloquearUsuario(Long id) {
        return usuarios.bloquear(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void guardar(Long usuarioId, Long promoId, String finalidad, String email, boolean aceptado) {
        Consentimiento registro = new Consentimiento();
        registro.setUsuarioId(usuarioId);
        registro.setPromocionId(promoId);
        registro.setFinalidad(finalidad);
        registro.setEmailAceptado(email);
        registro.setAceptado(aceptado);
        consentimientos.save(registro);
    }

    private static String requerido(String valor, int maximo, String campo) {
        if (valor == null || valor.isBlank()) throw error("Completá " + campo + ".");
        return opcional(valor, maximo);
    }

    private static String opcional(String valor, int maximo) {
        String texto = valor == null ? "" : valor.strip();
        if (texto.length() > maximo) throw error("Uno de los campos supera el largo permitido.");
        return texto;
    }

    private static ResponseStatusException error(String mensaje) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }
}
