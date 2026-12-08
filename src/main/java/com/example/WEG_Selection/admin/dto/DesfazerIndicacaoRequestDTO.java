package com.example.WEG_Selection.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Pedido para desfazer uma indicação feita por engano.
 *
 * <p>Atende RF23-A6 (specs/009-correcoes-do-administrador).</p>
 *
 * @param motivo por que a indicação está sendo desfeita
 */
@Schema(description = "Desfazer uma indicação feita por engano")
public record DesfazerIndicacaoRequestDTO(
        @Schema(description = "Motivo", example = "Aprendiz indicado para a vaga errada.")
        @NotBlank(message = "Informe o motivo.")
        @Size(max = 200, message = "O motivo deve ter no máximo 200 caracteres.")
        String motivo
) {
}
