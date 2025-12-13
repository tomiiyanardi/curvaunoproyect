package com.curvauno.curvaunoproyect.entities;

import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import com.curvauno.curvaunoproyect.enums.TipoReserva;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "reservas")
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class Reserva extends BaseEntity {

    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaTurnoInicio;
    private Integer duracionHoras;

    private BigDecimal precioTotalPactado;
    private BigDecimal montoSeniaPactado;

    private String preferenciaMpId; // ID de preferencia de MP

    @Enumerated(EnumType.STRING)
    private TipoReserva tipo;

    @Enumerated(EnumType.STRING)
    private EstadoReserva estado;

    // --- RELACIONES ---

    @ManyToOne(optional = false)
    @JoinColumn(name = "fk_usuario")
    private Usuario usuario;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "fk_pago", referencedColumnName = "id")
    private Pago pago;

    // Una reserva tiene muchos detalles (muchas butacas reservadas)
    @OneToMany(mappedBy = "reserva", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleReserva> detalles = new ArrayList<>();

    @Transient // Importante: Dice "Esto no se guarda en la base de datos, es solo para mostrar"
    private String urlPago;

    public void setDetalles(List<DetalleReserva> detalles) {
        this.detalles = detalles;
        for(DetalleReserva detalle : detalles) {
            detalle.setReserva(this);
        }
    }
}
