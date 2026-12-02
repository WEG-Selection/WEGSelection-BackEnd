package com.example.WEG_Selection.turma.dto;

import com.example.WEG_Selection.compartilhado.dto.ResumoDTO;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.turma.model.enums.Turno;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.LocalDate;

/**
 * Resumo de turma devolvido pela API. Curso, unidade, coordenador e gestor são
 * expostos apenas como {@link ResumoDTO} ({@code id} e {@code nome}), sem entidades
 * JPA e sem coleções inversas, evitando recursão na serialização.
 *
 * <p>Atende RF04-A5, RF04-A6, RF04-A10, RF04-A12 e RF04-A13
 * (specs/001-aprendizes-e-turmas).</p>
 *
 * @param id          identificador da turma
 * @param codigo      código da turma
 * @param ano         ano da turma
 * @param curso       curso como id e nome
 * @param unidade     unidade como id e nome
 * @param coordenador coordenador responsável como id e nome
 * @param gestor      gestor responsável como id e nome
 * @param dataInicio  data de início
 * @param dataFim     data de fim
 * @param status      status da turma
 * @param turno       turno da turma
 */
@Builder
@Schema(name = "TurmaResumo", description = "Resumo de turma com curso, unidade, coordenador e gestor como id e nome.")
public record TurmaResumo(

        @Schema(description = "Identificador da turma.", example = "1")
        Long id,

        @Schema(description = "Código da turma.", example = "MI-80")
        String codigo,

        @Schema(description = "Ano da turma.", example = "2026")
        Integer ano,

        @Schema(description = "Curso da turma.")
        ResumoDTO curso,

        @Schema(description = "Unidade da turma.")
        ResumoDTO unidade,

        @Schema(description = "Coordenador responsável pela turma.", nullable = true)
        ResumoDTO coordenador,

        @Schema(description = "Gestor responsável pela turma.", nullable = true)
        ResumoDTO gestor,

        @Schema(description = "Data de início da turma (ISO-8601).", example = "2026-02-01")
        LocalDate dataInicio,

        @Schema(description = "Data de fim da turma (ISO-8601).", example = "2026-12-15")
        LocalDate dataFim,

        @Schema(description = "Status da turma.", example = "EM_ANDAMENTO")
        Status status,

        @Schema(description = "Turno da turma.", example = "PRIMEIRO_TURNO")
        Turno turno
) {
}
