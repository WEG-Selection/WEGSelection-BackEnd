package com.example.WEG_Selection.curso.dto;

import com.example.WEG_Selection.disciplina.dto.DisciplinaResponseDTO;
import lombok.Builder;

import java.util.List;

@Builder
public record CursoResponseDTO(
        Long id,
        String nome,
        Integer cargaHorariaHoras,
        Boolean ativo,
        List<DisciplinaResponseDTO> disciplinas
) {}