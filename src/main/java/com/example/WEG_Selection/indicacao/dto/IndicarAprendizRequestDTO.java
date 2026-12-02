package com.example.WEG_Selection.indicacao.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Corpo de {@code POST /oportunidades/{id}/indicacoes} (RF14-A1).
 *
 * @param aprendizId aprendiz indicado
 */
@Schema(description = "Aprendiz a indicar para a oportunidade")
public record IndicarAprendizRequestDTO(
        @Schema(description = "Id do aprendiz", example = "1")
        @NotNull(message = "O aprendiz é obrigatório.")
        @Positive(message = "O id do aprendiz deve ser positivo.")
        Long aprendizId
) {
}
