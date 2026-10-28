package com.example.WEG_Selection.disciplina.dto;

import com.example.WEG_Selection.compartilhado.dto.ResumoDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

/**
 * Representação de saída de uma disciplina. O curso é exposto apenas como
 * {@link ResumoDTO}, quebrando o ciclo estrutural com {@code CursoResponseDTO}.
 *
 * <p>Atende RF08-A1 e RF08-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@Builder
@Schema(name = "Disciplina", description = "Disciplina vinculada a um curso.")
public record DisciplinaResponseDTO(

        @Schema(description = "Identificador da disciplina.", example = "7")
        Long id,

        @Schema(description = "Nome da disciplina.", example = "Programação Orientada a Objetos")
        String nome,

        @Schema(description = "Curso da disciplina.")
        ResumoDTO curso
) {
}
