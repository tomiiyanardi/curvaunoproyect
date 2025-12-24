package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.services.UsuarioServiceImpl;
import jakarta.servlet.http.HttpServletRequest; // <--- Import necesario
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Usuario usuarioActualizado) {
        try {
            Usuario usuarioExistente = usuarioService.findById(id);
            if (usuarioExistente == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("{\"error\":\"Usuario no encontrado\"}");
            }
            usuarioExistente.setNombre(usuarioActualizado.getNombre());
            usuarioExistente.setEmail(usuarioActualizado.getEmail());
            if (usuarioActualizado.getRol() != null) {
                usuarioExistente.setRol(usuarioActualizado.getRol());
            }
            return ResponseEntity.status(HttpStatus.OK).body(usuarioService.update(id, usuarioExistente));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("{\"error\":\"Error al actualizar: " + e.getMessage() + "\"}");
        }
    }

    // --- ELIMINAR USUARIO ---
    // VOLVEMOS A PONER @Override y quitamos el argumento 'force' de la firma
    // para que reemplace al del BaseController y no cause conflicto.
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