package com.example.WEG_Selection.compartilhado.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Referência resumida de uma entidade, com apenas identificador e nome.
 *
 * <p>Evita que DTOs de resposta carreguem entidades JPA e seus relacionamentos
 * bidirecionais. Atende à constituição, regra 4 (exposição mínima de dados).</p>
 *
 * @param id   identificador da entidade referenciada
 * @param nome nome de exibição da entidade referenciada
 */
@Schema(name = "Resumo", description = "Referência resumida com identificador e nome.")
public record ResumoDTO(

        @Schema(description = "Identificador da entidade referenciada.", example = "10")
        Long id,

        @Schema(description = "Nome de exibição da entidade referenciada.", example = "CentroWEG")
        String nome
) {
}
