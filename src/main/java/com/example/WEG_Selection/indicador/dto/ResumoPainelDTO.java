package com.example.WEG_Selection.indicador.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Resumo do painel (RF18-A1): total de aprendizes, taxa de alocação e a distribuição por
 * situação. Sempre vale {@code alocados + emProcesso + semOportunidade = total} (RF18-A3).
 *
 * @param total           aprendizes considerados
 * @param alocados        com alocação {@code ATIVA}
 * @param emProcesso      com indicação {@code INDICADA}, {@code EM_ENTREVISTA} ou {@code APROVADA}, sem alocação ativa
 * @param semOportunidade os demais
 * @param taxaAlocacao    alocados ÷ total, em % arredondado (denominador zero → 0)
 */
@Schema(description = "Resumo do painel por situação dos aprendizes")
public record ResumoPainelDTO(
        long total,
        long alocados,
        long emProcesso,
        long semOportunidade,
        int taxaAlocacao
) {
}
