package com.curvauno.curvaunoproyect.entities;

import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Consentimiento extends BaseEntity {
    private Long usuarioId;
    private Long promocionId;
    private String finalidad;
    private String emailAceptado;
    private boolean aceptado;
}
