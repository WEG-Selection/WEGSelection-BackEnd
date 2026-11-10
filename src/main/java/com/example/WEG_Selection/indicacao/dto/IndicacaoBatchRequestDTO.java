package com.example.WEG_Selection.indicacao.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Dados aceitos na criação de indicações em lote para uma mesma oportunidade.
 *
 * <p>Atende RF14-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 *
 * @param oportunidadeId identificador da oportunidade
 * @param aprendizesIds  identificadores dos aprendizes a indicar
 */
@Schema(name = "IndicacaoBatchRequest",
        description = "Dados para criação de indicações em lote.")
public record IndicacaoBatchRequestDTO(
        @NotNull(message = "O ID da oportunidade é obrigatório")
        @Schema(description = "Identificador da oportunidade.", example = "10")
        Long oportunidadeId,

        @NotEmpty(message = "A lista de IDs de aprendizes não pode estar vazia")
        @Schema(description = "Identificadores dos aprendizes.", example = "[201, 202, 203]")
        List<Long> aprendizesIds
) {}
