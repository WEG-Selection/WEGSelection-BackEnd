package com.example.WEG_Selection.indicacao.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * Dados aceitos na criação de uma indicação individual.
 *
 * <p>Atende RF14-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 *
 * @param oportunidadeId identificador da oportunidade
 * @param aprendizId     identificador do aprendiz indicado
 */
@Schema(name = "IndicacaoRequest", description = "Dados para criação de uma indicação.")
public record IndicacaoRequestDTO(
        @NotNull(message = "O ID da oportunidade é obrigatório")
        @Schema(description = "Identificador da oportunidade.", example = "10")
        Long oportunidadeId,

        @NotNull(message = "O ID do aprendiz é obrigatório")
        @Schema(description = "Identificador do aprendiz.", example = "201")
        Long aprendizId
) {}
