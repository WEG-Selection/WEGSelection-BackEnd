package com.example.WEG_Selection.aprendiz.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Área de interesse associada a um aprendiz, exposta apenas como identificador e nome.
 *
 * <p>Atende RF03 (specs/001-aprendizes-e-turmas).</p>
 *
 * @param id   identificador da área de interesse
 * @param nome nome da área de interesse
 */
public record AreaInteresseDTO(
        @Schema(description = "Identificador da área de interesse.", example = "1")
        Long id,

        @Schema(description = "Nome da área de interesse.", example = "Desenvolvimento de Software")
        String nome
) {}
