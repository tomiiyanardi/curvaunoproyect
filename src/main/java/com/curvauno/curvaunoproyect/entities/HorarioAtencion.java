package com.curvauno.curvaunoproyect.entities;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "horarios_atencion")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class HorarioAtencion extends BaseEntity {

    private LocalDate fecha; // Para días específicos
    private LocalTime horaApertura;
    private LocalTime horaCierre;
    private Boolean cerrado; // Por si es feriado o mantenimiento
}