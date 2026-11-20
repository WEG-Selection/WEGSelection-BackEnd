package com.example.WEG_Selection.indicacao.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corpo de {@code POST /indicacoes/{id}/cancelar} (RF14-A7).
 *
 * @param motivo motivo do cancelamento, gravado na indicação e na auditoria
 */
@Schema(description = "Motivo do cancelamento da indicação")
public record CancelarIndicacaoRequestDTO(
        @Schema(description = "Motivo do cancelamento", example = "Aprendiz desistiu da vaga.")
        @NotBlank(message = "O motivo é obrigatório.")
        @Size(max = 255, message = "O motivo deve ter no máximo 255 caracteres.")
        String motivo
) {
}
