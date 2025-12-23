package com.curvauno.curvaunoproyect.entities;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "horarios_semanales")
@Data
public class HorarioDia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String diaSemana; // LUNES, MARTES, etc.
    private Integer diaNumero; // 1=Lunes, 7=Domingo (Para ordenar)

    private boolean abierto;
    private String horaApertura; // "18:00"
    private String horaCierre;   // "00:00"
}