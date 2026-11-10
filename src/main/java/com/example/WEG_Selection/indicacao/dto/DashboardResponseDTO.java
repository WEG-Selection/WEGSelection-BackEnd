package com.example.WEG_Selection.indicacao.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Dados consolidados do dashboard de acompanhamento da gestão.
 *
 * <p>Atende RF18-A1, RF18-A2 e RF20-A1 (specs/006-indicadores).</p>
 *
 * @param metricasGerais         métricas gerais de aprendizes
 * @param situacaoAprendizes     distribuição por situação
 * @param comparativoTurmas      comparativo por turma
 * @param oportunidadesEmAberto  resumo de vagas das oportunidades
 */
@Schema(name = "DashboardResponse", description = "Dados consolidados do dashboard.")
public record DashboardResponseDTO(
        @Schema(description = "Métricas gerais de aprendizes.")
        MetricasGeraisDTO metricasGerais,

        @Schema(description = "Distribuição de aprendizes por situação.")
        List<SituacaoAprendizDTO> situacaoAprendizes,

        @Schema(description = "Comparativo por turma.")
        List<ComparativoTurmaDTO> comparativoTurmas,

        @Schema(description = "Resumo de vagas das oportunidades.")
        OportunidadesResumoDTO oportunidadesEmAberto
) {}
