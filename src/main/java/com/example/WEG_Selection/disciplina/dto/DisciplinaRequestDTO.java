package com.example.WEG_Selection.disciplina.dto;

import com.example.WEG_Selection.compartilhado.dto.ResumoDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados aceitos na criação ou edição de uma disciplina. O curso é referenciado
 * apenas pelo id e nome.
 *
 * <p>Atende RF08-A1 (specs/003-oportunidades-e-requisitos).</p>
 *
 * @param nome  nome da disciplina
 * @param curso curso ao qual a disciplina pertence
 */
@Schema(name = "DisciplinaRequest", description = "Dados para criação ou edição de disciplina.")
public record DisciplinaRequestDTO(

        @NotBlank(message = "O nome da disciplina é obrigatório")
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres")
        @Schema(description = "Nome da disciplina.", example = "Programação Orientada a Objetos")
        String nome,

        @Schema(description = "Curso da disciplina.")
        ResumoDTO curso
) {
}
