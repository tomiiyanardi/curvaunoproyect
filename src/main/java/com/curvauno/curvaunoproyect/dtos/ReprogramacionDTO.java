package com.curvauno.curvaunoproyect.dtos;

import lombok.Data;
import java.util.List;

@Data
public class ReprogramacionDTO {
    private Long idUsuario;
    private String nuevaFecha;
    private List<Long> nuevasButacasIds;
}