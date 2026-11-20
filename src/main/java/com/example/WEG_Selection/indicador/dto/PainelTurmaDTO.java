package com.example.WEG_Selection.indicador.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Situação dos aprendizes de uma turma (RF18-A2). Turma sem aprendizes aparece com zeros
 * (RF18-A4).
 *
 * @param turmaId         id da turma (usado para filtrar o resumo)
 * @param turma           código da turma
 * @param total           aprendizes da turma
 * @param alocados        com alocação ativa
 * @param emProcesso      em processo seletivo
 * @param semOportunidade sem oportunidade
 */
@Schema(description = "Situação dos aprendizes de uma turma")
public record PainelTurmaDTO(
        Long turmaId,
        String turma,
        long total,
        long alocados,
        long emProcesso,
        long semOportunidade
) {
}
