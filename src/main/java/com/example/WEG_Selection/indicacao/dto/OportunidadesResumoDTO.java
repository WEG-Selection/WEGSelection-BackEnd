package com.example.WEG_Selection.indicacao.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Resumo de vagas de oportunidades exibido no dashboard.
 *
 * <p>Atende RF20-A1 (specs/006-indicadores).</p>
 *
 * @param vagasAbertas          total de vagas abertas
 * @param vagasTotais           total de vagas cadastradas
 * @param percentualPreenchido  percentual de vagas abertas sobre o total
 */
@Schema(name = "OportunidadesResumo", description = "Resumo de vagas de oportunidades.")
public record OportunidadesResumoDTO(
        @Schema(description = "Total de vagas abertas.", example = "20")
        long vagasAbertas,

        @Schema(description = "Total de vagas cadastradas.", example = "35")
        long vagasTotais,

        @Schema(description = "Percentual preenchido.", example = "57.1")
        double percentualPreenchido
) {}
