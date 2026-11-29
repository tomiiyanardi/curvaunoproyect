package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.repositories.BaseRepository;
import com.curvauno.curvaunoproyect.repositories.ReservaRepository;
import com.curvauno.curvaunoproyect.repositories.UsuarioRepository;
import com.curvauno.curvaunoproyect.repositories.CanjeRepository;
import com.curvauno.curvaunoproyect.repositories.ConsentimientoRepository;
import jakarta.transaction.Transactional; // Importante: jakarta o javax según tu versión de Spring
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UsuarioServiceImpl extends BaseServiceImpl<Usuario, Long> {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ReservaRepository reservaRepository; // Inyectamos esto para poder borrar reservas

    @Autowired
    private CanjeRepository canjes;
    @Autowired
    private ConsentimientoRepository consentimientos;

    public UsuarioServiceImpl(BaseRepository<Usuario, Long> baseRepository) {
        super(baseRepository);
    }

    @Transactional
    public Usuario actualizarIdentidad(Long id, Usuario datos) {
        Usuario usuario = usuarioRepository.bloquear(id).orElseThrow();
        usuario.setNombre(datos.getNombre());
        usuario.setEmail(datos.getEmail());
        if (datos.getRol() != null) usuario.setRol(datos.getRol());
        return usuario;
    }

    @Transactional
    public Usuario actualizarTelefono(Long id, String telefono) {
        Usuario usuario = usuarioRepository.bloquear(id).orElseThrow();
        usuario.setTelefono(telefono);
        return usuario;
    }

    // --- NUEVO MÉTODO SEGURO PARA ELIMINAR ---
    @Transactional // <--- ESTO ES LA CLAVE: Todo ocurre en una misma transacción atómica
    public void eliminarUsuarioConValidacion(Long id, boolean force) throws Exception {
        usuarioRepository.bloquear(id).orElseThrow();

        // 1. Verificar si tiene reservas
        List<Reserva> reservas = reservaRepository.findByUsuarioId(id);

        if (!reservas.isEmpty()) {
            if (!force) {
                // Si tiene reservas y no forzamos, lanzamos excepción para que el Controller devuelva 409
                throw new Exception("CONFLICTO_RESERVAS");
            } else {
                // Si "force" es true, borramos las reservas primero
                reservaRepository.deleteAll(reservas);
            }
        }

        // 2. Ahora que está limpio (o no tenía), borramos al usuario
        canjes.deleteByUsuarioId(id);
        consentimientos.deleteByUsuarioId(id);
        usuarioRepository.deleteById(id);
    }
}
