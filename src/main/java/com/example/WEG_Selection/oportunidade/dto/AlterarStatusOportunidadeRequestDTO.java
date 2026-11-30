package com.example.WEG_Selection.oportunidade.dto;

import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * Corpo de {@code PATCH /oportunidades/{id}/status} (RF11-A1).
 *
 * @param status novo status da oportunidade
 */
@Schema(description = "Novo status da oportunidade")
public record AlterarStatusOportunidadeRequestDTO(
        @Schema(description = "Novo status: FINALIZADA ou CANCELADA (a partir de ABERTA)", example = "CANCELADA")
        @NotNull(message = "O status é obrigatório.")
        StatusOportunidade status
) {
}
