package com.example.WEG_Selection.indicacao.dto;

public record OportunidadesResumoDTO(
        long vagasAbertas,
        long vagasTotais,
        double percentualPreenchido
) {}