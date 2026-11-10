package com.example.WEG_Selection.oportunidade.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Requisito de uma oportunidade: técnico (disciplinas e nota mínima) ou comportamental.
 *
 * <p>Atende RF08-A2 e RF08-A3 (specs/003-oportunidades-e-requisitos).</p>
 *
 * @param id             identificador do requisito
 * @param descricao      descrição do requisito
 * @param tipo           tipo do requisito ({@code TECNICO} ou {@code COMPORTAMENTAL})
 * @param obrigatorio    indica se o requisito é obrigatório
 * @param notaMinima     nota mínima exigida (requisitos técnicos)
 * @param disciplinasIds identificadores das disciplinas vinculadas
 */
@Schema(name = "OportunidadeRequisito", description = "Requisito de uma oportunidade.")
public record OportunidadeRequisitoDTO(
        @Schema(description = "Identificador do requisito.", example = "33")
        Long id,

        @Schema(description = "Descrição do requisito.", example = "Conhecimento em Java")
        String descricao,

        @Schema(description = "Tipo do requisito.", example = "TECNICO")
        String tipo,

        @Schema(description = "Indica se o requisito é obrigatório.", example = "true")
        Boolean obrigatorio,

        @Schema(description = "Nota mínima exigida.", example = "7.0")
        BigDecimal notaMinima,

        @Schema(description = "Identificadores das disciplinas vinculadas.", example = "[7, 8]")
        Set<Long> disciplinasIds
) {}
