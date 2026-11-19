package com.example.WEG_Selection.matching.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

/**
 * Aprendiz no ranking de candidatos de uma oportunidade, com a explicação do score.
 * Não traz CPF, PCD nem dado de saúde (RF12-A10).
 *
 * <p>Atende RF12-A6, RF12-A7 e RF12-A10 (specs/004-matching).</p>
 *
 * @param posicao        posição sequencial (1, 2, 3…), sem repetição
 * @param destaque       {@code true} só para o 1º colocado
 * @param aprendizId     id do aprendiz
 * @param nome           nome completo
 * @param matricula      matrícula
 * @param turma          código da turma
 * @param score          score de 0 a 100, inteiro
 * @param mediaGlobal    média global (0 a 10)
 * @param mediaRelevante média nas disciplinas da vaga (0 a 10)
 * @param composicao     pontos por critério
 * @param requisitos     situação em cada requisito
 * @param alertas        avisos que não eliminam (SEM_NOTA, SEM_REGISTRO, USOU_MEDIA_GLOBAL)
 */
@Schema(name = "CandidatoRanqueado", description = "Aprendiz ranqueado para a oportunidade.")
public record CandidatoRanqueadoDTO(
        @Schema(description = "Posição no ranking.", example = "1")
        int posicao,
        @Schema(description = "Só o 1º colocado tem destaque.", example = "true")
        boolean destaque,
        @Schema(description = "Id do aprendiz.", example = "7")
        Long aprendizId,
        @Schema(description = "Nome completo.", example = "Aprendiz Fictício")
        String nome,
        @Schema(description = "Matrícula.", example = "FIC-0001")
        String matricula,
        @Schema(description = "Código da turma.", example = "TDS-2026")
        String turma,
        @Schema(description = "Score de 0 a 100.", example = "87")
        int score,
        @Schema(description = "Média global (0 a 10).", example = "8.50")
        BigDecimal mediaGlobal,
        @Schema(description = "Média nas disciplinas da vaga (0 a 10).", example = "9.10")
        BigDecimal mediaRelevante,
        ComposicaoDTO composicao,
        List<RequisitoAvaliadoDTO> requisitos,
        @Schema(description = "Alertas que não eliminam.", example = "[\"SEM_NOTA: Banco de Dados\"]")
        List<String> alertas
) {}
