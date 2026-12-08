package com.example.WEG_Selection.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Resultado de uma correção feita pelo administrador: o que mudou no registro corrigido e
 * os efeitos em outras indicações e na oportunidade.
 *
 * <p>Atende RF23 (specs/009-correcoes-do-administrador).</p>
 *
 * @param entidade              o que foi corrigido: {@code ENTREVISTA} ou {@code INDICACAO}
 * @param id                    id do registro corrigido
 * @param statusAnterior        status antes da correção
 * @param statusNovo            status depois da correção
 * @param indicacaoId           indicação envolvida
 * @param statusIndicacao       status da indicação depois da correção
 * @param indicacoesRestauradas indicações devolvidas ao processo (estavam anuladas pela seleção desfeita)
 * @param indicacoesAnuladas    indicações anuladas porque o aprendiz passou a ser selecionado
 * @param entrevistasCanceladas entrevistas agendadas canceladas ao desfazer a indicação
 * @param oportunidadeReaberta  oportunidade que voltou a ABERTA, ou {@code null}
 * @param aprendizNotificado    se o e-mail do novo resultado foi enviado ao aprendiz
 */
@Schema(description = "O que mudou com a correção do administrador")
public record CorrecaoResponseDTO(
        @Schema(description = "O que foi corrigido", example = "ENTREVISTA")
        String entidade,
        @Schema(description = "Id do registro corrigido", example = "12")
        Long id,
        @Schema(description = "Status antes da correção", example = "APROVADO")
        String statusAnterior,
        @Schema(description = "Status depois da correção", example = "REPROVADO")
        String statusNovo,
        @Schema(description = "Indicação envolvida", example = "30")
        Long indicacaoId,
        @Schema(description = "Status da indicação depois da correção", example = "REPROVADA")
        String statusIndicacao,
        @Schema(description = "Indicações devolvidas ao processo", example = "[31, 32]")
        List<Long> indicacoesRestauradas,
        @Schema(description = "Indicações anuladas porque o aprendiz passou a ser selecionado", example = "[]")
        List<Long> indicacoesAnuladas,
        @Schema(description = "Entrevistas agendadas canceladas", example = "[]")
        List<Long> entrevistasCanceladas,
        @Schema(description = "Oportunidade que voltou a ABERTA", example = "7")
        Long oportunidadeReaberta,
        @Schema(description = "Se o aprendiz recebeu o e-mail do novo resultado", example = "false")
        boolean aprendizNotificado
) {
}
