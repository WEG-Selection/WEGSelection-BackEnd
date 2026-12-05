package com.example.WEG_Selection.aprendiz.dto.processo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Competência marcada pelos coordenadores nas conversas do aprendiz e quantas vezes ela
 * apareceu. Atende RF22-A3 (specs/008-aprendizes-do-autor-do-processo).
 *
 * @param nome       nome da competência
 * @param quantidade quantas conversas marcaram a competência
 */
@Schema(description = "Competência e quantas vezes foi marcada nas conversas")
public record CompetenciaContagemDTO(
        @Schema(description = "Nome da competência", example = "Comunicativo")
        String nome,
        @Schema(description = "Quantas conversas marcaram a competência", example = "3")
        long quantidade
) {
}
