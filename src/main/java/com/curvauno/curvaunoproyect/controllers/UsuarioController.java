package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.enums.Rol;
import com.curvauno.curvaunoproyect.services.UsuarioServiceImpl;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping(path = "api/usuarios")
public class UsuarioController extends BaseControllerImpl<Usuario, UsuarioServiceImpl> {

    @Autowired
    private UsuarioServiceImpl usuarioService;

    // Inyectamos la petición para poder leer parámetros sin romper la firma del método padre
    @Autowired
    private HttpServletRequest request;

    @Override
    @GetMapping("/{id}")
    public ResponseEntity<?> getOne(@PathVariable Long id) {
        if (!esTitularOAdmin(id)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        return super.getOne(id);
    }

    @Override
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Usuario usuarioActualizado) {
        try {
            return ResponseEntity.ok(usuarioService.actualizarIdentidad(id, usuarioActualizado));
        } catch (java.util.NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("{\"error\":\"Error al actualizar: " + e.getMessage() + "\"}");
        }
    }

    // =========================================================
    // 📱 NUEVO: ENDPOINT PARA ACTUALIZAR EL TELÉFONO
    // =========================================================
    @PutMapping("/{id}/telefono")
    public ResponseEntity<?> actualizarTelefono(@PathVariable Long id, @RequestBody java.util.Map<String, String> requestData) {
        if (!esTitularOAdmin(id)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        try {
            return ResponseEntity.ok(usuarioService.actualizarTelefono(id, requestData.get("telefono")));
        } catch (java.util.NoSuchElementException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("{\"error\":\"Error al actualizar teléfono: " + e.getMessage() + "\"}");
        }
    }

    private boolean esTitularOAdmin(Long id) {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return principal instanceof Usuario usuario && (usuario.getRol() == Rol.ADMIN || usuario.getId().equals(id));
    }


    // --- ELIMINAR USUARIO ---
    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        try {
            // 1. Extraemos el parámetro 'force' manualmente del request
            String forceParam = request.getParameter("force");
            boolean force = forceParam != null && Boolean.parseBoolean(forceParam);

            // 2. Llamamos al servicio con la lógica transaccional
            usuarioService.eliminarUsuarioConValidacion(id, force);

            return ResponseEntity.status(HttpStatus.NO_CONTENT).build();

        } catch (Exception e) {
            // Capturamos la excepción "CONFLICTO_RESERVAS" lanzada por el Service
            if ("CONFLICTO_RESERVAS".equals(e.getMessage())) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body("{\"error\":\"CONFLICTO_RESERVAS\"}");
            }
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("{\"error\":\"Error al eliminar: " + e.getMessage() + "\"}");
        }
    }
}
