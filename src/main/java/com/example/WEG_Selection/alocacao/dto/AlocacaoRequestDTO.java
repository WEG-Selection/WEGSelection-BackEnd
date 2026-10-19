package com.example.WEG_Selection.alocacao.dto;

import jakarta.validation.constraints.NotNull;

public record AlocacaoRequestDTO(
        @NotNull(message = "O ID da turma é obrigatório")
        Long turmaId,

        @NotNull(message = "O ID da disciplina é obrigatório")
        Long disciplinaId,

        Long instrutorId,

        Integer cargaHorariaAlocada
) {}