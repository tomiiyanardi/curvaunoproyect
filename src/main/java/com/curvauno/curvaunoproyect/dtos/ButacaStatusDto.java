package com.curvauno.curvaunoproyect.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ButacaStatusDto {
    private Long id;
    private String nombre;
    private BigDecimal precioBase;
    private boolean disponible; // true = verde, false = rojo/gris
    private String motivo; // "Reservada", "En proceso de pago", etc.
    private boolean esVip;
}