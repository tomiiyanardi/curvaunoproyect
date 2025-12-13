package com.curvauno.curvaunoproyect.entities;

import com.curvauno.curvaunoproyect.enums.Rol;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "usuarios")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class Usuario extends BaseEntity {

    @Column(unique = true, nullable = false)
    private String email;

    private String nombre;

    private String googleId; // Para login con Google

    @Enumerated(EnumType.STRING)
    private Rol rol;

    private LocalDateTime fechaRegistro;
}