package com.example.WEG_Selection.aprendiz.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Identificação resumida de um aprendiz dentro de uma turma, usada na listagem de
 * aprendizes da turma.
 *
 * <p>Atende RF04 (specs/001-aprendizes-e-turmas).</p>
 *
 * @param id        identificador do aprendiz
 * @param matricula matrícula do aprendiz
 * @param nome      nome completo do aprendiz
 */
public record AprendizInTurmaDTO(
        @Schema(description = "Identificador do aprendiz.", example = "1")
        Long id,

        @Schema(description = "Matrícula do aprendiz.", example = "20260001")
        String matricula,

        @Schema(description = "Nome completo do aprendiz.", example = "Maria Silva Souza")
        String nome
){}
