package com.example.WEG_Selection.indicacao.dto;

import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * Corpo de {@code PATCH /indicacoes/{id}/status} (RF15-A2).
 *
 * @param status novo status da indicação, dentro da máquina de estados da spec 005
 */
@Schema(description = "Novo status da indicação")
public record AlterarStatusIndicacaoRequestDTO(
        @Schema(description = "Novo status (transições da máquina de estados)", example = "EM_ENTREVISTA")
        @NotNull(message = "O status é obrigatório.")
        StatusIndicacao status
) {
}
