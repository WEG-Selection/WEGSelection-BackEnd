package com.example.WEG_Selection.matching.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Composição do score por critério: mostra por que o aprendiz subiu no ranking.
 *
 * <p>Atende RF12-A7 (specs/004-matching).</p>
 *
 * @param mediaRelevante média nas disciplinas dos requisitos técnicos
 * @param obrigatorios   requisitos obrigatórios atendidos
 * @param desejaveis     requisitos desejáveis atendidos
 * @param mediaGlobal    média global do aprendiz
 */
@Schema(name = "ComposicaoMatching", description = "Pontos por critério do score.")
public record ComposicaoDTO(
        CriterioDTO mediaRelevante,
        CriterioDTO obrigatorios,
        CriterioDTO desejaveis,
        CriterioDTO mediaGlobal
) {}
