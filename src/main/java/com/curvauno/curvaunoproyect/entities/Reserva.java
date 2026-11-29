package com.curvauno.curvaunoproyect.entities;

import com.curvauno.curvaunoproyect.enums.EstadoReserva;
import com.curvauno.curvaunoproyect.enums.TipoReserva;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonProperty;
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
    private BigDecimal descuentoPromocion;
    private Long promocionId;

    @Transient
    @EqualsAndHashCode.Exclude
    @ToString.Exclude
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<Canje> canjes = List.of();

    @Column(columnDefinition = "boolean default false")
    private boolean reprogramada = false;

    @Enumerated(EnumType.STRING)
    private TipoReserva tipo;

    @Enumerated(EnumType.STRING)
    private EstadoReserva estado;

    // --- RELACIONES ---

    @ManyToOne(optional = false)
    @JoinColumn(name = "fk_usuario")
    private Usuario usuario;

    @OneToMany(mappedBy = "reserva", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleReserva> detalles = new ArrayList<>();

    // Opcional: Si quieres guardar notas que deje el admin (Ej: "Pagó en efectivo en el local")
    @Column(length = 500)
    private String notasAdmin;

    public void setDetalles(List<DetalleReserva> detalles) {
        this.detalles = detalles;
        for(DetalleReserva detalle : detalles) {
            detalle.setReserva(this);
        }
    }
}
