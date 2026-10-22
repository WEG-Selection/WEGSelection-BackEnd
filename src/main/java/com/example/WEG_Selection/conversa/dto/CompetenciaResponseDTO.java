package com.example.WEG_Selection.conversa.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Competência do catálogo devolvida em {@code GET /competencias} e no marcador
 * de competência de uma conversa.
 *
 * <p>Os sinônimos são as palavras que, junto com o nome, alimentam a busca por
 * palavra-chave do texto da conversa no matching (spec 004) — RF05-A6.</p>
 *
 * <p>Atende RF05-A6 (specs/002-conversas-e-interesses).</p>
 */
@Schema(name = "Competencia", description = "Competência do catálogo fixo de tags, com os sinônimos usados na busca do matching.")
public record CompetenciaResponseDTO(

        @Schema(description = "Identificador da competência", example = "1")
        Long id,

        @Schema(description = "Nome da competência", example = "Comunicativo")
        String nome,

        @Schema(description = "Sinônimos em português usados na busca por palavra-chave do texto da conversa",
                example = "[\"comunicacao\", \"expressao\", \"dialogo\"]")
        List<String> sinonimos
) {
}
