package com.example.WEG_Selection.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;

/**
 * Pendência do processo seletivo: algo parado ou incompleto que precisa de atenção.
 *
 * @param tipo       código (OPORTUNIDADE_PRAZO_VENCIDO, ENTREVISTA_ATRASADA, INDICACAO_PARADA,
 *                   TURMA_SEM_RESPONSAVEL, APRENDIZ_SEM_MEDIA)
 * @param descricao  explicação para mostrar na tela
 * @param entidade   o que está pendente (OPORTUNIDADE, ENTREVISTA, INDICACAO, TURMA, APRENDIZ)
 * @param entidadeId id do item, para o front abrir o detalhe
 * @param titulo     nome do item (título da vaga, código da turma, nome do aprendiz...)
 * @param desde      desde quando está pendente, quando se aplica
 */
@Schema(description = "Pendência do processo seletivo")
public record PendenciaDTO(
        String tipo,
        String descricao,
        String entidade,
        Long entidadeId,
        String titulo,
        OffsetDateTime desde
) {
}
