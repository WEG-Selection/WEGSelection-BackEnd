package com.example.WEG_Selection.alocacao.dto;

import com.example.WEG_Selection.disciplina.dto.DisciplinaResponseDTO;
import com.example.WEG_Selection.turma.dto.TurmaResponseDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import lombok.Builder;

@Builder
public record AlocacaoResponseDTO(
        Long id,
        TurmaResponseDTO turma,
        DisciplinaResponseDTO disciplina,
        UsuarioResponseDTO instrutor,
        Integer cargaHorariaAlocada
) {}