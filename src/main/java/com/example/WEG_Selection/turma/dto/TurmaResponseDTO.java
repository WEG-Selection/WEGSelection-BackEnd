package com.example.WEG_Selection.turma.dto;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.turma.model.enums.Turno;
import com.example.WEG_Selection.unidade.model.Unidade;
import lombok.Builder;

import java.time.LocalDate;
import java.util.Set;

/**
 * Dados de saída de uma turma. Conforme o DER v3, expõe o coordenador e o gestor
 * apenas como id e nome ({@link ResponsavelTurmaDTO}), sem dados sensíveis.
 *
 * <p>Atende RF04-A5, RF04-A6 e RF04-A13 (specs/001-aprendizes-e-turmas).</p>
 */
@Builder
public record TurmaResponseDTO(
    Long id,
    String codigo,
    Integer ano,
    Curso curso,
    Unidade unidade,
    ResponsavelTurmaDTO coordenador,
    ResponsavelTurmaDTO gestor,
    Set<Aprendiz> aprendizes,
    LocalDate dataInicio,
    LocalDate dataFim,
    Status status,
    Turno turno
){}
