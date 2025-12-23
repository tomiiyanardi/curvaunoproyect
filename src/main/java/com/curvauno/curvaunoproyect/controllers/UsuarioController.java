package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.services.UsuarioServiceImpl;
import org.springframework.beans.factory.annotation.Autowired; // Importante
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping(path = "api/usuarios")
public class UsuarioController extends BaseControllerImpl<Usuario, UsuarioServiceImpl> {

    @Autowired
    private UsuarioServiceImpl usuarioService;

    @Override
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Usuario usuarioActualizado) {
        try {
            // Usamos 'usuarioService' en lugar de 'service'
            Usuario usuarioExistente = usuarioService.findById(id);

            if (usuarioExistente == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Usuario no encontrado");
            }

            // 1. Actualizamos datos básicos
            usuarioExistente.setNombre(usuarioActualizado.getNombre());
            usuarioExistente.setEmail(usuarioActualizado.getEmail());

            // 2. Actualizamos el ROL (Lo que el Admin necesita cambiar)
            if (usuarioActualizado.getRol() != null) {
                usuarioExistente.setRol(usuarioActualizado.getRol());
            }

            // 3. LA CLAVE: NO tocamos la contraseña si viene nula
            // Si el front manda password (raro en este caso), la actualizamos.
            // Si no, dejamos la que ya estaba en la BD.
            if (usuarioActualizado.getPassword() != null && !usuarioActualizado.getPassword().isEmpty()) {
                usuarioExistente.setPassword(usuarioActualizado.getPassword());
            }
            // Si es null, simplemente no hacemos setPassword, manteniendo la vieja.

            return ResponseEntity.status(HttpStatus.OK).body(usuarioService.update(id, usuarioExistente));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("{\"error\":\"Error al actualizar usuario: " + e.getMessage() + "\"}");
        }
    }

    // 2. MÉTODO PERSONALIZADO PARA BORRAR (DELETE)
    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        try {
            return ResponseEntity.status(HttpStatus.NO_CONTENT).body(usuarioService.delete(id));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("{\"error\":\"Error al eliminar usuario.\"}");
        }
    }
}