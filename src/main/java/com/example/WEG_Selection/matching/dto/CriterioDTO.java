package com.example.WEG_Selection.matching.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Pontos obtidos e máximo possível num critério do score.
 *
 * <p>Atende RF12-A7 (specs/004-matching).</p>
 *
 * @param pontos pontos obtidos, com uma casa decimal
 * @param maximo peso do critério no perfil de pesos
 */
@Schema(name = "CriterioMatching", description = "Pontos obtidos e máximo de um critério do score.")
public record CriterioDTO(
        @Schema(description = "Pontos obtidos.", example = "35.6")
        BigDecimal pontos,
        @Schema(description = "Máximo do critério no perfil de pesos.", example = "40")
        int maximo
) {}
