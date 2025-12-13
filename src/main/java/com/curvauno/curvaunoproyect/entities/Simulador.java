package com.curvauno.curvaunoproyect.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "simuladores")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class Simulador extends BaseEntity {

    @Column(nullable = false)
    private String nombre;

    private String descripcion;

    private String fotoUrl;

    // Podrías tener un Enum para el estado (DISPONIBLE, MANTENIMIENTO, OCUPADO)
    // private EstadoSimulador estado;
}