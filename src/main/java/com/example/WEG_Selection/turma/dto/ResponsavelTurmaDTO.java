package com.example.WEG_Selection.turma.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Representação resumida de um responsável por turma (coordenador ou gestor),
 * com apenas id e nome, sem expor dados sensíveis do usuário.
 *
 * <p>Atende RF04-A6 (specs/001-aprendizes-e-turmas).</p>
 *
 * @param id   identificador do usuário
 * @param nome nome do usuário
 */
@Schema(description = "Responsável pela turma (coordenador ou gestor).")
public record ResponsavelTurmaDTO(
        @Schema(description = "Identificador do usuário.", example = "10")
        Long id,
        @Schema(description = "Nome do usuário.", example = "Maria Souza")
        String nome
) {
}
