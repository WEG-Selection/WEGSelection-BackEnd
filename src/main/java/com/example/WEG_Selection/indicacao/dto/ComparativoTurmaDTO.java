package com.example.WEG_Selection.indicacao.dto;

public record ComparativoTurmaDTO(
        String turma,
        long alocados,
        long emProcesso,
        long semOportunidade,
        long total
) {}