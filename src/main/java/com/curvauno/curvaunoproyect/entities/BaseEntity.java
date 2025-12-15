package com.curvauno.curvaunoproyect.entities;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.io.Serializable;
import java.time.LocalDateTime; // Recomendado usar LocalDateTime en lugar de Date en Java moderno

@MappedSuperclass // ¡Crucial! Dice: "No crees una tabla para esto, pero pon estas columnas en las tablas de los hijos"
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Data
public class BaseEntity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @CreationTimestamp
    @Column(name = "fecha_alta", updatable = false)
    private LocalDateTime fechaAlta;

    @UpdateTimestamp
    @Column(name = "fecha_modificacion")
    private LocalDateTime fechaModificacion;

    // Baja lógica (Soft Delete)
    @Column(name = "deleted", columnDefinition = "boolean default false")
    private boolean deleted = Boolean.FALSE;
}