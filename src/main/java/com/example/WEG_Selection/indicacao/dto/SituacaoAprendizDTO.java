package com.example.WEG_Selection.indicacao.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Distribuição de aprendizes por situação, usada nas barras do dashboard.
 *
 * <p>Atende RF18-A1 e RF18-A2 (specs/006-indicadores).</p>
 *
 * @param status     situação do aprendiz
 * @param quantidade quantidade de aprendizes na situação
 * @param percentual percentual sobre o total
 */
@Schema(name = "SituacaoAprendiz", description = "Quantidade e percentual de aprendizes por situação.")
public record SituacaoAprendizDTO(
        @Schema(description = "Situação do aprendiz.", example = "Alocados")
        String status,

        @Schema(description = "Quantidade de aprendizes na situação.", example = "12")
        long quantidade,

        @Schema(description = "Percentual sobre o total.", example = "60.0")
        double percentual
) {}
