package com.example.WEG_Selection.indicacao.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record IndicacaoBatchRequestDTO(
        @NotNull(message = "O ID da oportunidade é obrigatório")
        Long oportunidadeId,

        @NotEmpty(message = "A lista de IDs de aprendizes não pode estar vazia")
        List<Long> aprendizesIds
) {}