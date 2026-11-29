package com.curvauno.curvaunoproyect.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class ItemMercado extends BaseEntity {
    @Version
    private Long version;
    private String nombre;
    @Column(length = 1000)
    private String descripcion;
    @Column(columnDefinition = "text")
    private String imagen;
    private int puntos;
    private Integer stock;
    private boolean activo;
    @Column(unique = true)
    private String tipoEspecial;

    public boolean isPasaporte() {
        return "PASAPORTE".equals(tipoEspecial);
    }
}
