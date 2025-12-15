package com.curvauno.curvaunoproyect.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ReservaRequest {
    private LocalDateTime fechaTurnoInicio;
    private Integer duracionHoras;

    // Objeto anidado para el Usuario
    private UsuarioIdDto usuario;

    // Lista de detalles
    private List<DetalleRequestDto> detalles;

    // --- CLASES INTERNAS PÚBLICAS Y ESTÁTICAS (Para que el Service las vea) ---

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UsuarioIdDto {
        private Long id; // Corregido a Long según tu diagrama
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DetalleRequestDto {
        private ButacaIdDto butaca;
        private BigDecimal precioUnitario;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ButacaIdDto {
        private Long id; // Corregido a Long según tu diagrama
    }
}