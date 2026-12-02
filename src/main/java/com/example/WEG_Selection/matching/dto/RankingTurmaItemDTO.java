package com.example.WEG_Selection.matching.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Aprendiz no ranking técnico da turma.
 *
 * <p>Atende RF13-A1 (specs/004-matching).</p>
 *
 * @param posicao     posição sequencial, sem repetição
 * @param aprendizId  id do aprendiz
 * @param nome        nome completo
 * @param matricula   matrícula
 * @param mediaGlobal classificação técnica: média global de 0 a 10 (RF13-A3)
 */
@Schema(name = "RankingTurmaItem", description = "Aprendiz no ranking técnico da turma.")
public record RankingTurmaItemDTO(
        @Schema(description = "Posição na turma.", example = "1")
        int posicao,
        @Schema(description = "Id do aprendiz.", example = "7")
        Long aprendizId,
        @Schema(description = "Nome completo.", example = "Aprendiz Fictício")
        String nome,
        @Schema(description = "Matrícula.", example = "FIC-0001")
        String matricula,
        @Schema(description = "Média global (0 a 10).", example = "8.75", nullable = true)
        BigDecimal mediaGlobal
) {}
