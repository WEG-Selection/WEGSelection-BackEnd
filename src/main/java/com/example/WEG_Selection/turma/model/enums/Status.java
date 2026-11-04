package com.example.WEG_Selection.turma.model.enums;

/**
 * Situação de uma turma no seu ciclo de vida. Determina, entre outras regras, se a
 * turma aceita novos aprendizes (turmas {@code CANCELADA} e {@code FINALIZADA} não aceitam).
 *
 * <p>Atende RF03-A3, RF04-A5 e RF04-A10 (specs/001-aprendizes-e-turmas).</p>
 */
public enum Status {
        PLANEJADA,
        ATIVA,
        FINALIZADA,
        CANCELADA
}
