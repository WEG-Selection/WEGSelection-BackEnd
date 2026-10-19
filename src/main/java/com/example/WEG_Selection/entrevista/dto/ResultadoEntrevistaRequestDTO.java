package com.example.WEG_Selection.entrevista.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResultadoEntrevistaRequestDTO(
        @NotBlank(message = "O resultado é obrigatório")
        @Size(max = 30)
        String resultado,

        String observacao,
        Long registradoPorId
) {}