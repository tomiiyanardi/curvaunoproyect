package com.curvauno.curvaunoproyect.services;

import com.curvauno.curvaunoproyect.entities.NotificacionAdmin;
import com.curvauno.curvaunoproyect.repositories.NotificacionAdminRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificacionAdminService {
    private final NotificacionAdminRepository notificaciones;

    public void crear(String tipo, Long referenciaId, String mensaje) {
        NotificacionAdmin aviso = new NotificacionAdmin();
        aviso.setTipo(tipo);
        aviso.setReferenciaId(referenciaId);
        aviso.setMensaje(mensaje);
        notificaciones.save(aviso);
    }

    public long pendientes() {
        return notificaciones.countByVistaEnIsNull();
    }

    public List<NotificacionAdmin> listar() {
        return notificaciones.findTop50ByVistaEnIsNullOrderByIdAsc();
    }

    @Transactional
    public void marcarVistas(List<Long> ids) {
        Instant ahora = Instant.now();
        notificaciones.findAllById(ids).stream()
                .filter(aviso -> aviso.getVistaEn() == null)
                .forEach(aviso -> aviso.setVistaEn(ahora));
    }
}
