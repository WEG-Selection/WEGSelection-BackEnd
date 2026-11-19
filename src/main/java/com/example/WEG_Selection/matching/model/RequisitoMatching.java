package com.example.WEG_Selection.matching.model;

import com.example.WEG_Selection.oportunidade.model.enums.TipoRequisito;

import java.math.BigDecimal;
import java.util.List;

/**
 * Requisito da vaga já preparado para o cálculo do matching, sem dependência de JPA.
 *
 * <p>Atende a seção 4 da spec 004 (specs/004-matching).</p>
 *
 * @param id          id do requisito
 * @param descricao   texto do requisito
 * @param tipo        técnico ou comportamental
 * @param obrigatorio se elimina o candidato quando não é atendido
 * @param notaMinima  nota mínima de um requisito técnico
 * @param disciplinas nomes das disciplinas ligadas a um requisito técnico, como cadastrados
 */
public record RequisitoMatching(
        Long id,
        String descricao,
        TipoRequisito tipo,
        boolean obrigatorio,
        BigDecimal notaMinima,
        List<String> disciplinas
) {}
