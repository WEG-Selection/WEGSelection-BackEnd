package com.example.WEG_Selection.curso.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CursoRequestDTO(
        @NotBlank(message = "O nome do curso é obrigatório")
        @Size(max = 200, message = "O nome deve ter no máximo 200 caracteres")
        String nome,

        Integer cargaHorariaHoras,

        Boolean ativo
) {}