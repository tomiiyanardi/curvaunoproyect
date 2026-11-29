package com.curvauno.curvaunoproyect.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Getter
@Setter
public class Promocion extends BaseEntity {
    private LocalDate desde;
    private LocalDate hasta;
    private String razonSocial;
    private String cuit;
    private String domicilio;
    private String contacto;
    @Column(length = 6000)
    private String condiciones;
    @Column(length = 2000)
    private String privacidad;
}
