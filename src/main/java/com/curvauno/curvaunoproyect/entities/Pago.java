package com.curvauno.curvaunoproyect.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "pagos")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class Pago extends BaseEntity {

    private String mpPaymentId; // ID de MercadoPago
    private String mpStatus;    // Estado de MercadoPago
    private BigDecimal montoPagado;
    private LocalDateTime fechaPago;

    // Un pago pertenece a una reserva
    @OneToOne(mappedBy = "pago")
    @JsonIgnore
    private Reserva reserva;
}