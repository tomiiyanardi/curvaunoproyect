package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Canje;
import com.curvauno.curvaunoproyect.entities.ItemMercado;
import com.curvauno.curvaunoproyect.entities.NotificacionAdmin;
import com.curvauno.curvaunoproyect.entities.Promocion;
import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.services.MercadoService;
import com.curvauno.curvaunoproyect.services.NotificacionAdminService;
import com.curvauno.curvaunoproyect.services.PromocionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BeneficiosController {
    private final MercadoService mercado;
    private final PromocionService promociones;
    private final NotificacionAdminService avisos;

    public record Preferencias(boolean promocionesEmail, boolean terminosAceptados) {}
    public record Aceptacion(Long promocionId, boolean promocionesEmail) {}
    public record Compra(Long version, UUID operacion) {}
    public record Seleccion(List<Long> ids) {}

    @GetMapping("/promocion")
    public ResponseEntity<Promocion> promocion() {
        return promociones.activa().map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/beneficios/preferencias")
    public Preferencias preferencias(@AuthenticationPrincipal Usuario usuario) {
        return new Preferencias(promociones.marketing(usuario.getId()), promociones.activa()
                .map(promo -> promociones.acepto(usuario.getId(), promo.getId())).orElse(false));
    }

    @PostMapping("/beneficios/aceptacion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void aceptar(@AuthenticationPrincipal Usuario usuario, @RequestBody Aceptacion datos) {
        promociones.aceptar(usuario.getId(), datos.promocionId(), datos.promocionesEmail());
    }

    @DeleteMapping("/beneficios/promociones-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retirar(@AuthenticationPrincipal Usuario usuario) {
        promociones.retirarMarketing(usuario.getId());
    }

    @GetMapping("/beneficios/mercado")
    public List<ItemMercado> catalogo() {
        return mercado.catalogo(false);
    }

    @GetMapping("/beneficios/canjes")
    public MercadoService.Saldo misCanjes(@AuthenticationPrincipal Usuario usuario) {
        return mercado.estado(usuario.getId());
    }

    @PostMapping("/beneficios/mercado/{id}/canjear")
    public Canje canjear(@AuthenticationPrincipal Usuario usuario, @PathVariable Long id, @RequestBody Compra datos) {
        return mercado.comprar(usuario.getId(), id, datos.version(), datos.operacion());
    }

    @GetMapping("/admin/promocion")
    public ResponseEntity<Promocion> promocionAdmin() {
        return promociones.ultima().map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/admin/promocion")
    public Promocion publicar(@RequestBody PromocionService.Datos datos) {
        return promociones.publicar(datos);
    }

    @GetMapping(value = "/admin/promociones-email.csv", produces = "text/csv")
    public ResponseEntity<String> suscriptos() {
        StringBuilder csv = new StringBuilder("email\r\n");
        promociones.correosSuscriptos().forEach(email -> csv.append('"')
                .append(email.replace("\"", "\"\"")).append("\"\r\n"));
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=promociones-curva-uno.csv")
                .header("Cache-Control", "no-store")
                .contentType(org.springframework.http.MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(csv.toString());
    }

    @GetMapping(value = "/admin/promocion/{version}/aceptaciones.csv", produces = "text/csv")
    public ResponseEntity<String> aceptaciones(@PathVariable Long version) {
        StringBuilder csv = new StringBuilder("usuario_id,version,fecha_alta\r\n");
        promociones.aceptaciones(version).forEach(c -> csv.append(c.getUsuarioId()).append(',')
                .append(c.getPromocionId()).append(',').append(c.getFechaAlta()).append("\r\n"));
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=aceptaciones-promocion.csv")
                .header("Cache-Control", "no-store")
                .contentType(org.springframework.http.MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(csv.toString());
    }

    @GetMapping("/admin/mercado")
    public List<ItemMercado> administrarCatalogo() {
        return mercado.catalogo(true);
    }

    @PostMapping("/admin/mercado")
    public ItemMercado nuevoItem(@RequestBody MercadoService.DatosItem datos) {
        return mercado.guardar(null, datos, false);
    }

    @PutMapping("/admin/mercado/{id}")
    public ItemMercado editarItem(@PathVariable Long id, @RequestBody MercadoService.DatosItem datos) {
        return mercado.guardar(id, datos, false);
    }

    @PutMapping("/admin/mercado/pasaporte")
    public ItemMercado guardarPasaporte(@RequestBody MercadoService.DatosItem datos) {
        return mercado.guardar(null, datos, true);
    }

    @PutMapping("/admin/canjes/{id}/entregar")
    public Canje entregar(@PathVariable Long id) {
        return mercado.entregar(id);
    }

    @GetMapping("/admin/notificaciones")
    public List<NotificacionAdmin> notificaciones() {
        return avisos.listar();
    }

    @GetMapping("/admin/notificaciones/pendientes")
    public long pendientes() {
        return avisos.pendientes();
    }

    @PutMapping("/admin/notificaciones/vistas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void vistas(@RequestBody Seleccion seleccion) {
        avisos.marcarVistas(ids(seleccion, 50));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> error(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(Map.of("error", ex.getReason() == null ? "El recurso no está disponible." : ex.getReason()));
    }

    private static List<Long> ids(Seleccion seleccion, int maximo) {
        if (seleccion.ids() == null || seleccion.ids().size() > maximo || seleccion.ids().stream().anyMatch(i -> i == null || i <= 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selección inválida.");
        }
        return seleccion.ids();
    }
}
