package com.example.WEG_Selection.unidade.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

/**
 * Representação de saída de uma unidade, sem entidades JPA e sem as coleções
 * inversas de usuários e turmas (que causariam recursão e excesso de dados).
 *
 * <p>Atende RF03-A1 e RF03-A2 (specs/001-aprendizes-e-turmas).</p>
 */
@Builder
@Schema(name = "Unidade", description = "Unidade da WEG com dados cadastrais básicos.")
public record UnidadeResponseDTO(

        @Schema(description = "Identificador da unidade.", example = "3")
        Long id,

        @Schema(description = "Nome da unidade.", example = "CentroWEG")
        String nome,

        @Schema(description = "Sigla da unidade.", example = "CW")
        String sigla,

        @Schema(description = "Cidade da unidade.", example = "Jaraguá do Sul")
        String cidade,

        @Schema(description = "UF da unidade.", example = "SC")
        String estado,

        @Schema(description = "Indica se a unidade está ativa.", example = "true")
        Boolean ativo
) {
}
