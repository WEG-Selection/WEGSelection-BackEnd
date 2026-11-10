package com.example.WEG_Selection.indicacao.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Métricas gerais de aprendizes exibidas no topo do dashboard.
 *
 * <p>Atende RF18-A1 e RF18-A3 (specs/006-indicadores).</p>
 *
 * @param totalAprendizes  total de aprendizes
 * @param taxaAlocacao     percentual de alocação
 * @param alocados         quantidade de aprendizes alocados
 * @param emProcesso       quantidade de aprendizes em processo
 * @param semOportunidade  quantidade de aprendizes sem oportunidade
 */
@Schema(name = "MetricasGerais", description = "Métricas gerais de aprendizes do dashboard.")
public record MetricasGeraisDTO(
        @Schema(description = "Total de aprendizes.", example = "20")
        long totalAprendizes,

        @Schema(description = "Percentual de alocação.", example = "60.0")
        double taxaAlocacao,

        @Schema(description = "Quantidade de aprendizes alocados.", example = "12")
        long alocados,

        @Schema(description = "Quantidade de aprendizes em processo.", example = "5")
        long emProcesso,

        @Schema(description = "Quantidade de aprendizes sem oportunidade.", example = "3")
        long semOportunidade
) {}
