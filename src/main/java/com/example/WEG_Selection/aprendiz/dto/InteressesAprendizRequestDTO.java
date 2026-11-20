package com.example.WEG_Selection.aprendiz.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.Set;

/**
 * Corpo de {@code POST} e {@code PUT /aprendizes/{id}/interesses} (RF05-A7).
 *
 * @param areasInteresseIds áreas de interesse a adicionar ({@code POST}) ou o conjunto
 *                          completo que substitui o atual ({@code PUT})
 */
@Schema(description = "Áreas de interesse do aprendiz")
public record InteressesAprendizRequestDTO(
        @Schema(description = "Ids das áreas de interesse", example = "[1, 3]")
        @NotNull(message = "Informe a lista de áreas de interesse.")
        Set<@NotNull @Positive Long> areasInteresseIds
) {
}
