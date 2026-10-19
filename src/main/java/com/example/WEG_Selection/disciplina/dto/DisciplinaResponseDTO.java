package com.example.WEG_Selection.disciplina.dto;
import com.example.WEG_Selection.curso.dto.CursoResponseDTO;
import lombok.Builder;

@Builder
public record DisciplinaResponseDTO(
        Long id,
        String nome,
        CursoResponseDTO curso
) {}