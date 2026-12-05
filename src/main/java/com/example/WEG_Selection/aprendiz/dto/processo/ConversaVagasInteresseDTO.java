package com.example.WEG_Selection.aprendiz.dto.processo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;

/**
 * Última conversa "Vagas de interesse" do aprendiz, mostrada ao autor do processo.
 *
 * <p>Exceção provisória à constituição, regra 4 (texto de conversa só para
 * {@code CONVERSA_VISUALIZAR}): liberada só para esta conversa, ainda a validar com a
 * stakeholder. Atende RF22-A6 (specs/008-aprendizes-do-autor-do-processo).</p>
 *
 * @param data     quando a conversa aconteceu
 * @param conteudo texto da conversa (HTML do editor)
 */
@Schema(description = "Última conversa 'Vagas de interesse' do aprendiz")
public record ConversaVagasInteresseDTO(
        @Schema(description = "Quando a conversa aconteceu", example = "2026-11-20T10:00:00-03:00")
        OffsetDateTime data,
        @Schema(description = "Texto da conversa (HTML do editor)", example = "<p>Gosta de APIs e banco de dados.</p>")
        String conteudo
) {
}
