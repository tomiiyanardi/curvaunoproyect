package com.curvauno.curvaunoproyect.dtos;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ReservaRequest {

    private LocalDateTime fechaTurnoInicio;
    private Integer duracionHoras;
    private Long promocionId;

    private UsuarioDto usuario;

    private List<DetalleRequestDto> detalles;

    @Data
    public static class UsuarioDto {
        private Long id;
    }

    @Data
    public static class DetalleRequestDto {
        private ButacaDto butaca;
        private BigDecimal precioUnitario;
    }

    @Data
    public static class ButacaDto {
        private Long id;
    }
}
