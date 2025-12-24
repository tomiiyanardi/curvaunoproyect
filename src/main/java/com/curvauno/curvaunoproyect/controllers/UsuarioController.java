package com.curvauno.curvaunoproyect.controllers;

import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.repositories.ReservaRepository;
import com.curvauno.curvaunoproyect.services.UsuarioServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping(path = "api/usuarios")
public class UsuarioController extends BaseControllerImpl<Usuario, UsuarioServiceImpl> {

    @Autowired
    private UsuarioServiceImpl usuarioService;

    @Autowired
    private ReservaRepository reservaRepository;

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

    // --- ELIMINAR USUARIO (Con lógica de Force) ---
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id, @RequestParam(required = false, defaultValue = "false") boolean force) {
        try {
            // Si viene el flag "force=true", borramos primero las reservas
            if (force) {
                List<Reserva> reservasDelUsuario = reservaRepository.findByUsuarioId(id);
                reservaRepository.deleteAll(reservasDelUsuario);
            }

            // Intentamos borrar al usuario
            return ResponseEntity.status(HttpStatus.NO_CONTENT).body(usuarioService.delete(id));

        } catch (DataIntegrityViolationException e) {
            // Si falla por claves foráneas (tiene reservas) y no se forzó, devolvemos 409 Conflict con mensaje específico
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("{\"error\":\"CONFLICTO_RESERVAS\"}");

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("{\"error\":\"Error al eliminar usuario: " + e.getMessage() + "\"}");
        }
    }
}