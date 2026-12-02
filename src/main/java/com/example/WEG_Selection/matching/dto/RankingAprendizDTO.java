package com.example.WEG_Selection.matching.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Resposta de {@code GET /aprendizes/{id}/ranking}: posição do aprendiz na turma e média.
 *
 * <p>Atende RF13-A2 e RF13-A4 (specs/004-matching).</p>
 *
 * @param aprendizId  id do aprendiz
 * @param nome        nome completo
 * @param turmaId     id da turma
 * @param turma       código da turma
 * @param posicao     posição na turma; {@code null} se o aprendiz não está {@code ATIVO}
 * @param totalTurma  aprendizes ativos na turma
 * @param mediaGlobal média global (0 a 10)
 */
@Schema(name = "RankingAprendiz", description = "Posição do aprendiz no ranking técnico da turma.")
public record RankingAprendizDTO(
        @Schema(description = "Id do aprendiz.", example = "7")
        Long aprendizId,
        @Schema(description = "Nome completo.", example = "Aprendiz Fictício")
        String nome,
        @Schema(description = "Id da turma.", example = "1")
        Long turmaId,
        @Schema(description = "Código da turma.", example = "TDS-2026")
        String turma,
        @Schema(description = "Posição na turma; nula se o aprendiz não está ATIVO.", example = "3", nullable = true)
        Integer posicao,
        @Schema(description = "Aprendizes ativos na turma.", example = "25")
        int totalTurma,
        @Schema(description = "Média global (0 a 10).", example = "8.75", nullable = true)
        BigDecimal mediaGlobal
) {}
