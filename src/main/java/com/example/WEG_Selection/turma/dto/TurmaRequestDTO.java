package com.example.WEG_Selection.turma.dto;

import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.unidade.model.Unidade;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

/**
 * Dados de entrada para o cadastro de uma turma. Curso e unidade são referenciados
 * pelas respectivas entidades.
 *
 * <p>Atende RF04-A5 (specs/001-aprendizes-e-turmas).</p>
 *
 * @param codigo    código da turma
 * @param ano       ano da turma
 * @param curso     curso da turma
 * @param unidade   unidade da turma
 * @param dataInicio data de início
 * @param dataFim   data de fim
 * @param status    status da turma
 */
@Schema(name = "TurmaRequest", description = "Dados de entrada para cadastro de turma.")
public record TurmaRequestDTO (
        @Schema(description = "Código da turma.", example = "MI-80")
        String codigo,

        @Schema(description = "Ano da turma.", example = "2026")
        Integer ano,

        @Schema(description = "Curso da turma.")
        Curso curso,

        @Schema(description = "Unidade da turma.")
        Unidade unidade,

        @Schema(description = "Data de início (ISO-8601).", example = "2026-02-01")
        LocalDate dataInicio,

        @Schema(description = "Data de fim (ISO-8601).", example = "2026-12-15")
        LocalDate dataFim,

        @Schema(description = "Status da turma.", example = "ATIVA")
        Status status
){
}
