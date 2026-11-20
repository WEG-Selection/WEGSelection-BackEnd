package com.example.WEG_Selection.indicador.dto;

import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

/**
 * Indicadores de oportunidades (RF20-A1).
 *
 * @param vagasAbertas     vagas livres nas oportunidades disponíveis (ABERTA e no prazo),
 *                         descontando as indicações aprovadas
 * @param vagasCadastradas soma das vagas de todas as oportunidades consideradas
 * @param percentual       vagas abertas ÷ cadastradas, em % arredondado (denominador zero → 0)
 * @param porStatus        quantidade de oportunidades por status (todos os status aparecem)
 */
@Schema(description = "Vagas abertas x cadastradas e oportunidades por status")
public record IndicadoresOportunidadesDTO(
        long vagasAbertas,
        long vagasCadastradas,
        int percentual,
        Map<StatusOportunidade, Long> porStatus
) {
}
