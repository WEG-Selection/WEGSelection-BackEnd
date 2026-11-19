package com.example.WEG_Selection.oportunidade.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Requisito estruturado de uma oportunidade: técnico (ligado a disciplinas e com nota
 * mínima) ou comportamental (ligado a uma competência), marcado como obrigatório ou
 * desejável.
 *
 * <p>Atende RF08-A2 e RF08-A3 (specs/003-oportunidades-e-requisitos).</p>
 */
@Schema(name = "OportunidadeRequisito", description = "Requisito estruturado de uma oportunidade.")
public record OportunidadeRequisitoDTO(
        @Schema(description = "Identificador do requisito.", example = "1")
        Long id,

        @Schema(description = "Descrição do requisito.", example = "Conhecimento em Java")
        String descricao,

        @Schema(description = "Tipo do requisito: TECNICO ou COMPORTAMENTAL.", example = "TECNICO")
        String tipo,

        @Schema(description = "Indica se o requisito é obrigatório.", example = "true")
        Boolean obrigatorio,

        @Schema(description = "Nota mínima exigida (0 a 10) para requisitos técnicos.", example = "7.00")
        BigDecimal notaMinima,

        @Schema(description = "Ids das disciplinas vinculadas ao requisito técnico.")
        Set<Long> disciplinasIds,

        @Schema(description = "Competência ligada ao requisito comportamental.", example = "3")
        Long competenciaId
) {}
