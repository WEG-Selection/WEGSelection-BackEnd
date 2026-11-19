package com.example.WEG_Selection.matching.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Resposta de {@code GET /turmas/{id}/ranking}: aprendizes ativos da turma por média
 * global decrescente, desempate por nome A–Z, paginado.
 *
 * <p>Atende RF13-A1 e RF13-A4 (specs/004-matching).</p>
 *
 * @param turmaId    id da turma
 * @param turma      código da turma
 * @param total      aprendizes ativos na turma
 * @param page       página atual (começa em 0)
 * @param size       tamanho da página
 * @param totalPages total de páginas
 * @param itens      aprendizes da página
 */
@Schema(name = "RankingTurmaResponse", description = "Ranking técnico da turma.")
public record RankingTurmaResponseDTO(
        @Schema(description = "Id da turma.", example = "1")
        Long turmaId,
        @Schema(description = "Código da turma.", example = "TDS-2026")
        String turma,
        @Schema(description = "Aprendizes ativos na turma.", example = "25")
        int total,
        @Schema(description = "Página atual.", example = "0")
        int page,
        @Schema(description = "Tamanho da página.", example = "20")
        int size,
        @Schema(description = "Total de páginas.", example = "2")
        int totalPages,
        List<RankingTurmaItemDTO> itens
) {}
