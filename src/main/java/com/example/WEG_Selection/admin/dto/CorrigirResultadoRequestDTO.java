package com.example.WEG_Selection.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Pedido de correção do resultado de uma entrevista pelo administrador.
 *
 * <p>Atende RF23-A1 e RF23-A5 (specs/009-correcoes-do-administrador).</p>
 *
 * @param resultado         novo resultado: {@code APROVADO}, {@code REPROVADO} ou {@code PENDENTE}
 * @param motivo            por que o resultado está sendo corrigido
 * @param notificarAprendiz envia ao aprendiz o e-mail do novo resultado (padrão: não envia)
 */
@Schema(description = "Correção do resultado de uma entrevista")
public record CorrigirResultadoRequestDTO(
        @Schema(description = "Novo resultado: APROVADO, REPROVADO ou PENDENTE (volta a entrevista para AGENDADA)",
                example = "PENDENTE")
        @NotBlank(message = "Informe o novo resultado.")
        String resultado,
        @Schema(description = "Motivo da correção", example = "Resultado registrado na entrevista errada.")
        @NotBlank(message = "Informe o motivo da correção.")
        @Size(max = 200, message = "O motivo deve ter no máximo 200 caracteres.")
        String motivo,
        @Schema(description = "Enviar ao aprendiz o e-mail do novo resultado", example = "false")
        Boolean notificarAprendiz
) {
}
