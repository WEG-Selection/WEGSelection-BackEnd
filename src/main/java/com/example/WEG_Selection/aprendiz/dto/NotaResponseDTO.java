package com.example.WEG_Selection.aprendiz.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Nota de um aprendiz em uma matéria, com o código do enum e o nome de exibição.
 *
 * <p>Atende RF07-A6 (specs/001-aprendizes-e-turmas).</p>
 *
 * @param codigoMateria código da matéria (valor do enum)
 * @param nomeMateria   nome de exibição da matéria
 * @param nota          nota de 0 a 10
 */
public record NotaResponseDTO(
        @Schema(description = "Código da matéria (valor do enum).", example = "PROGRAMACAO_BACK_END")
        String codigoMateria,

        @Schema(description = "Nome de exibição da matéria.", example = "Programação Back-End")
        String nomeMateria,

        @Schema(description = "Nota da matéria, de 0 a 10.", example = "9.5")
        BigDecimal nota
) {}
