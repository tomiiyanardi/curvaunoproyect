package com.curvauno.curvaunoproyect.entities;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "configuraciones")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class Configuracion extends BaseEntity {

    private BigDecimal precioPorHoraBase;
    private BigDecimal montoSeniaPorButaca;
    private LocalDateTime ultimaActualizacion;
}