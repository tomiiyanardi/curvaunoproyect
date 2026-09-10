package com.curvauno.curvaunoproyect.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "butacas")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class Butaca extends BaseEntity {

    private String nombre;
    private Boolean activo;

    @Column(name = "es_vip")
    private Boolean esVip = false;
}