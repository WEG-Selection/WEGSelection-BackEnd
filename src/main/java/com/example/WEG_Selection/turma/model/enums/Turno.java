package com.example.WEG_Selection.turma.model.enums;

import lombok.Getter;

/**
 * Turno de uma turma: combinação de períodos prevista na spec
 * ({@code MANHA_TARDE} ou {@code TARDE_NOITE}). Cada valor carrega o rótulo de
 * exibição devolvido por {@code GET /turnos}.
 *
 * <p>Atende RF04-A13 (specs/001-aprendizes-e-turmas).</p>
 */
@Getter
public enum Turno {

    PRIMEIRO_TURNO("1° TURNO"),
    SEGUNDO_TURNO("2° TURNO");

    /**
     * -- GETTER --
     *  Rótulo legível do turno para exibição ao usuário (ex.: "Manhã/Tarde").
     *
     * @return rótulo de exibição do turno
     */
    private final String rotulo;

    Turno(String rotulo) {
        this.rotulo = rotulo;
    }

}
