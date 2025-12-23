package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.services.UsuarioServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping(path = "api/usuarios")
public class UsuarioController extends BaseControllerImpl<Usuario, UsuarioServiceImpl> {

    @Autowired
    private UsuarioServiceImpl usuarioService;

    // --- EDITAR USUARIO (ROL, NOMBRE, EMAIL) ---
    @Override
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Usuario usuarioActualizado) {
        try {
            Usuario usuarioExistente = usuarioService.findById(id);
            if (usuarioExistente == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("{\"error\":\"Usuario no encontrado\"}");
            }

            // Actualizamos datos básicos
            usuarioExistente.setNombre(usuarioActualizado.getNombre());
            usuarioExistente.setEmail(usuarioActualizado.getEmail());

            // Actualizamos Rol
            if (usuarioActualizado.getRol() != null) {
                usuarioExistente.setRol(usuarioActualizado.getRol());
            }

            // NO tocamos la contraseña (se mantiene la vieja)

            return ResponseEntity.status(HttpStatus.OK).body(usuarioService.update(id, usuarioExistente));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("{\"error\":\"Error al actualizar: " + e.getMessage() + "\"}");
        }
    }

    // --- ELIMINAR USUARIO ---
    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        try {
            // Intentamos borrar
            return ResponseEntity.status(HttpStatus.NO_CONTENT).body(usuarioService.delete(id));

        } catch (DataIntegrityViolationException e) {
            // Este error salta si el usuario tiene Reservas asociadas (Foreign Key)
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("{\"error\":\"No se puede eliminar: El usuario tiene reservas o historial asociado.\"}");

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("{\"error\":\"Error al eliminar usuario: " + e.getMessage() + "\"}");
        }
    }
}