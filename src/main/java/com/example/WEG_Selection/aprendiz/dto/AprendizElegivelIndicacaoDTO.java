
package com.example.WEG_Selection.aprendiz.dto;

import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(
        name = "AprendizElegivelIndicacao",
        description = "Dados de um aprendiz elegível para indicação."
)
public record AprendizElegivelIndicacaoDTO(

        @Schema(description = "Identificador do aprendiz.", example = "201")
        Long id,

        @Schema(description = "Nome completo do aprendiz.", example = "Maria Silva Souza")
        String nomeCompleto,

        @Schema(description = "Matrícula do aprendiz.", example = "20260001")
        String matricula,

        @Schema(description = "Identificador da turma.", example = "24")
        Long turmaId,

        @Schema(description = "Data de conclusão do curso.", example = "2027-02-15")
        LocalDate dataFimCurso,

        @Schema(description = "Status atual do aprendiz.", example = "ATIVO")
        StatusAprendiz status,

        @Schema(description = "Informa se o aprendiz já foi indicado.", example = "false")
        boolean indicado
) {}
