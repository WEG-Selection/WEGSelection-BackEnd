package com.example.WEG_Selection.disciplina.dto;

import com.example.WEG_Selection.curso.dto.CursoResponseDTO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DisciplinaRequestDTO(
        @NotBlank(message = "O nome da disciplina é obrigatório")
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres")
        String nome,
        CursoResponseDTO curso
) {}