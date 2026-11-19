package com.example.WEG_Selection.matching.model.enums;

/**
 * Situação de um aprendiz diante de um requisito da vaga.
 *
 * <ul>
 *   <li>{@code ATENDE}: técnico com média ≥ nota mínima, ou comportamental com ao menos uma evidência; pontua.</li>
 *   <li>{@code NAO_ATENDE}: técnico com média abaixo do mínimo; num obrigatório, elimina.</li>
 *   <li>{@code SEM_NOTA}: disciplina ainda sem nota; não pontua, não elimina, gera alerta.</li>
 *   <li>{@code SEM_REGISTRO}: nenhuma evidência nas conversas; não pontua, não elimina, gera alerta.</li>
 * </ul>
 *
 * <p>Atende a seção 4 e RF12-A3 da spec 004 (specs/004-matching).</p>
 */
public enum StatusRequisito {
    ATENDE,
    NAO_ATENDE,
    SEM_NOTA,
    SEM_REGISTRO
}
