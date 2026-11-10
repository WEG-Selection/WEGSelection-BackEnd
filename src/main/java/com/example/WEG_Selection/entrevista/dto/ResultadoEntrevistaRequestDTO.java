package com.example.WEG_Selection.entrevista.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada para registrar o resultado de uma entrevista.
 *
 * <p>Atende RF16-A3 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Schema(name = "ResultadoEntrevistaRequest", description = "Dados para registrar o resultado de uma entrevista.")
public record ResultadoEntrevistaRequestDTO(
        @Schema(description = "Resultado da entrevista.", example = "APROVADO")
        @NotBlank(message = "O resultado é obrigatório")
        @Size(max = 30)
        String resultado,

        @Schema(description = "Observações sobre o resultado.", example = "Bom desempenho técnico.")
        String observacao,

        @Schema(description = "Id do usuário que está registrando o resultado.", example = "3")
        Long registradoPorId
) {}
