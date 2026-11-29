package com.curvauno.curvaunoproyect.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter
@Setter
public class NotificacionAdmin extends BaseEntity {
    private String tipo;
    @Column(length = 500)
    private String mensaje;
    private Long referenciaId;
    private Instant vistaEn;
}
