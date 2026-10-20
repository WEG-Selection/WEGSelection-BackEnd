package com.example.WEG_Selection.turma.model.enums;

/**
 * Turno de uma turma: combinação de períodos prevista na spec
 * ({@code MANHA_TARDE} ou {@code TARDE_NOITE}). Cada valor carrega o rótulo de
 * exibição devolvido por {@code GET /turnos}.
 *
 * <p>Atende RF04-A13 (specs/001-aprendizes-e-turmas).</p>
 */
public enum Turno {

    MANHA_TARDE("Manhã/Tarde"),
    TARDE_NOITE("Tarde/Noite");

    private final String rotulo;

    Turno(String rotulo) {
        this.rotulo = rotulo;
    }

    /**
     * Rótulo legível do turno para exibição ao usuário (ex.: "Manhã/Tarde").
     *
     * @return rótulo de exibição do turno
     */
    public String getRotulo() {
        return rotulo;
    }
}
