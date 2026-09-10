package com.curvauno.curvaunoproyect.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "detalles_reserva")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class DetalleReserva extends BaseEntity {

    private BigDecimal precioUnitario; // Precio congelado de esa butaca en ese momento

    @ManyToOne(optional = false)
    @JoinColumn(name = "fk_reserva")
    @JsonIgnore
    private Reserva reserva;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fk_butaca")
    private Butaca butaca;
}