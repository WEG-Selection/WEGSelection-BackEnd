package com.example.WEG_Selection.aprendiz.dto;

import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

/**
 * Contador das vagas de um aprendiz, contadas pelas indicações dele.
 *
 * @param aprendizId id do aprendiz
 * @param vagas      vagas em que o aprendiz está ou esteve no processo: todas as indicações,
 *                   menos as {@code RETIRADA}
 * @param emAndamento indicações {@code INDICADA} ou {@code EM_ENTREVISTA}
 * @param aprovadas  indicações {@code APROVADA}
 * @param porStatus  quantidade de indicações por status (todos os status aparecem)
 */
@Schema(description = "Quantas vagas o aprendiz tem, pelas indicações dele")
public record ContadorVagasAprendizDTO(
        @Schema(description = "Id do aprendiz", example = "1")
        Long aprendizId,
        @Schema(description = "Vagas do aprendiz: indicações que não foram retiradas", example = "3")
        long vagas,
        @Schema(description = "Indicações INDICADA ou EM_ENTREVISTA", example = "2")
        long emAndamento,
        @Schema(description = "Indicações APROVADA", example = "1")
        long aprovadas,
        @Schema(description = "Indicações por status")
        Map<StatusIndicacao, Long> porStatus
) {
}
