package com.curvauno.curvaunoproyect.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "operacion"}))
@Getter
@Setter
public class Canje extends BaseEntity {
    private Long usuarioId;
    private Long reservaId;
    private UUID operacion;
    private String item;
    private int puntos;
    private int sellos;
    private Instant entregadoEn;
}
