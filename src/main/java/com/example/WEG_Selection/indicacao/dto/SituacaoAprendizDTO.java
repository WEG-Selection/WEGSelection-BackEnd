package com.example.WEG_Selection.indicacao.dto;

public record SituacaoAprendizDTO(
        String status,
        long quantidade,
        double percentual
) {}