package com.example.WEG_Selection.turma.dto;

import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.unidade.model.Unidade;

import java.time.LocalDate;

public record TurmaRequestDTO (
        String codigo,
        Integer ano,
        Curso curso,
        Unidade unidade,
        LocalDate dataInicio,
        LocalDate dataFim,
        Status status
){
}
