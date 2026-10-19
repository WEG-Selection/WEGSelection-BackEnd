package com.example.WEG_Selection.disciplina.dto;
import lombok.Builder;

@Builder
public record DisciplinaResponseDTO(
        Long id,
        String nome,
        CursoResponseDTO curso
) {}