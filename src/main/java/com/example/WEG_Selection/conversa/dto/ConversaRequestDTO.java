package com.example.WEG_Selection.conversa.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Corpo do registro de uma conversa (RF05-A1).
 *
 * <p>O autor <strong>não</strong> faz parte do corpo: é sempre o usuário
 * logado (RF05-A1). O assunto é opcional; o conteúdo é obrigatório e tem no
 * máximo 5000 caracteres (RF05-A5).</p>
 *
 * <p>Atende RF05-A1 e RF05-A5 (specs/002-conversas-e-interesses).</p>
 */
@Schema(name = "ConversaRequest", description = "Dados do registro de uma conversa. O autor é sempre o usuário logado.")
public record ConversaRequestDTO(

        @Schema(description = "Assunto opcional da conversa", example = "Acompanhamento da semana", maxLength = 200)
        @Size(max = 200, message = "O assunto deve ter no máximo 200 caracteres")
        String assunto,

        @Schema(description = "Texto da conversa, obrigatório", example = "Apresentou boa comunicação no feedback do grupo.", maxLength = 5000)
        @NotBlank(message = "O conteúdo da conversa é obrigatório")
        @Size(max = 5000, message = "O conteúdo da conversa deve ter no máximo 5000 caracteres")
        String conteudo,

        @Schema(description = "Ids das competências marcadas na conversa (catálogo de competencia_tag)",
                example = "[1, 2]")
        List<Long> competencias
) {
}
