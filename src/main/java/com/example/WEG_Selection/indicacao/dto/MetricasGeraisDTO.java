package com.example.WEG_Selection.indicacao.dto;

public record MetricasGeraisDTO(
        long totalAprendizes,
        double taxaAlocacao,
        long alocados,
        long emProcesso,
        long semOportunidade
) {}