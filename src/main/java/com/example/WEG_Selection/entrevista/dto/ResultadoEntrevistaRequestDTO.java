package com.example.WEG_Selection.entrevista.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados aceitos no registro do resultado de uma entrevista.
 *
 * <p>Atende RF16-A3 (specs/005-indicacoes-entrevistas-alocacao).</p>
 *
 * @param resultado       resultado da entrevista (aprovado, reprovado ou pendente)
 * @param observacao      observações sobre o resultado
 * @param registradoPorId identificador do usuário que registra
 */
@Schema(name = "ResultadoEntrevistaRequest",
        description = "Dados para registro do resultado de uma entrevista.")
public record ResultadoEntrevistaRequestDTO(
        @NotBlank(message = "O resultado é obrigatório")
        @Size(max = 30)
        @Schema(description = "Resultado da entrevista.", example = "APROVADO")
        String resultado,

        @Schema(description = "Observações sobre o resultado.", example = "Bom desempenho técnico.")
        String observacao,

        @Schema(description = "Identificador do usuário que registra o resultado.", example = "12")
        Long registradoPorId
) {}
