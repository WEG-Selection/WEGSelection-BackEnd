package com.example.WEG_Selection.indicacao.dto;

import jakarta.validation.constraints.NotNull;

public record IndicacaoRequestDTO(
        @NotNull(message = "O ID da oportunidade é obrigatório")
        Long oportunidadeId,

        @NotNull(message = "O ID do aprendiz é obrigatório")
        Long aprendizId
) {}