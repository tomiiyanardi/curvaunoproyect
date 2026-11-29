package com.curvauno.curvaunoproyect.entities;

import com.fasterxml.jackson.annotation.JsonSetter;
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

    public static final int PUNTOS_POR_BUTACA_PREDETERMINADOS = 15;

    private BigDecimal precioPorHoraBase;
    private BigDecimal montoSeniaPorButaca;
    private Integer puntosPorButaca;
    private LocalDateTime ultimaActualizacion;

    @JsonSetter("puntosPorButaca")
    public void leerPuntosPorButaca(BigDecimal valor) {
        if (valor == null) {
            puntosPorButaca = null;
            return;
        }
        int puntos = valor.intValueExact();
        if (puntos < 0) throw new IllegalArgumentException("Los puntos por butaca deben ser mayores o iguales a cero.");
        puntosPorButaca = puntos;
    }

    // --- NUEVOS CAMPOS: MARKETING Y TORNEOS ---

    // Fecha y hora del próximo torneo (Ej: "2026-12-31T20:00:00")
    @Column(name = "fecha_proximo_torneo")
    private LocalDateTime fechaProximoTorneo;

    // Límite de inscriptos (Ej: 30)
    @Column(name = "cupos_torneo")
    private Integer cuposTorneo;

    // Pista/Circuito a correr (Ej: "Interlagos - Brasil")
    @Column(name = "circuito_torneo")
    private String circuitoTorneo;

    // --- PODIO DEL TORNEO ANTERIOR ---
    // NUEVO: Circuito del Podio Anterior
    @Column(name = "circuito_podio_anterior")
    private String circuitoPodioAnterior;

    @Column(name = "ganador_primer_puesto")
    private String ganadorPrimerPuesto;

    @Column(name = "tiempo_primer_puesto")
    private String tiempoPrimerPuesto;

    @Column(name = "ganador_segundo_puesto")
    private String ganadorSegundoPuesto;

    @Column(name = "tiempo_segundo_puesto")
    private String tiempoSegundoPuesto;

    @Column(name = "ganador_tercer_puesto")
    private String ganadorTercerPuesto;

    @Column(name = "tiempo_tercer_puesto")
    private String tiempoTercerPuesto;

    @Column(name = "precio_por_hora_vip")
    private BigDecimal precioPorHoraVip;

    @Column(name = "monto_senia_vip")
    private BigDecimal montoSeniaVip;
}
