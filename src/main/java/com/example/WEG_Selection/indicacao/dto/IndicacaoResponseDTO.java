package com.example.WEG_Selection.indicacao.dto;

import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;

public record IndicacaoResponseDTO(
        Long id,
        Long oportunidadeId,
        Long aprendizId,
        String nomeAprendiz,
        String matriculaAprendiz,
        StatusIndicacao status
) {}