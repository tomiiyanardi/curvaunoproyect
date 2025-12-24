package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.Reserva;
import com.curvauno.curvaunoproyect.entities.Usuario;
import com.curvauno.curvaunoproyect.repositories.BaseRepository;
import com.curvauno.curvaunoproyect.repositories.ReservaRepository;
import com.curvauno.curvaunoproyect.repositories.UsuarioRepository;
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

    public UsuarioServiceImpl(BaseRepository<Usuario, Long> baseRepository) {
        super(baseRepository);
    }

    // --- NUEVO MÉTODO SEGURO PARA ELIMINAR ---
    @Transactional // <--- ESTO ES LA CLAVE: Todo ocurre en una misma transacción atómica
    public void eliminarUsuarioConValidacion(Long id, boolean force) throws Exception {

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
        usuarioRepository.deleteById(id);
    }
}