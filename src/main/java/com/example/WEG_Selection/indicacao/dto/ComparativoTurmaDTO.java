package com.example.WEG_Selection.indicacao.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Comparativo da situação dos aprendizes por turma, usado no dashboard.
 *
 * <p>Atende RF18-A2 (specs/006-indicadores).</p>
 *
 * @param turma           identificação da turma
 * @param alocados        quantidade de aprendizes alocados
 * @param emProcesso      quantidade de aprendizes em processo
 * @param semOportunidade quantidade de aprendizes sem oportunidade
 * @param total           total de aprendizes da turma
 */
@Schema(name = "ComparativoTurma",
        description = "Situação dos aprendizes de uma turma.")
public record ComparativoTurmaDTO(
        @Schema(description = "Identificação da turma.", example = "2026-1")
        String turma,

        @Schema(description = "Quantidade de aprendizes alocados.", example = "12")
        long alocados,

        @Schema(description = "Quantidade de aprendizes em processo.", example = "5")
        long emProcesso,

        @Schema(description = "Quantidade de aprendizes sem oportunidade.", example = "3")
        long semOportunidade,

        @Schema(description = "Total de aprendizes da turma.", example = "20")
        long total
) {}
