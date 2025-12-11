package com.curvauno.curvaunoproyect.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "usuarios")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class Usuario extends BaseEntity { 

    @Column(nullable = false)
    private String nombre;

    private String apellido;

    @Column(unique = true)
    private String email;
}