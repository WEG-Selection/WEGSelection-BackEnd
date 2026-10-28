package com.example.WEG_Selection.curso.dto;

import com.example.WEG_Selection.disciplina.dto.DisciplinaResponseDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.util.List;

/**
 * Representação de saída de um curso, com suas disciplinas. As disciplinas não
 * devolvem o curso novamente, evitando ciclo na serialização.
 *
 * <p>Atende RF08-A1 e RF08-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@Builder
@Schema(name = "Curso", description = "Curso da WEG Selection com suas disciplinas.")
public record CursoResponseDTO(

        @Schema(description = "Identificador do curso.", example = "2")
        Long id,

        @Schema(description = "Nome do curso.", example = "Desenvolvimento de Sistemas")
        String nome,

        @Schema(description = "Carga horária total em horas.", example = "1200")
        Integer cargaHorariaHoras,

        @Schema(description = "Indica se o curso está ativo.", example = "true")
        Boolean ativo,

        @Schema(description = "Disciplinas do curso.")
        List<DisciplinaResponseDTO> disciplinas
) {
}
