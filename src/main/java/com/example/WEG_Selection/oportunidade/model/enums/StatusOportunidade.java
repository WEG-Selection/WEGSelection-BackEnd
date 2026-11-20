package com.example.WEG_Selection.oportunidade.model.enums;

/**
 * Situação da oportunidade (RF11, specs/003-oportunidades-e-requisitos).
 *
 * <p>Transições válidas: {@code ABERTA → FINALIZADA} e {@code ABERTA → CANCELADA}.
 * {@code FINALIZADA} e {@code CANCELADA} são finais (RF11-A1). A oportunidade também vai a
 * {@code FINALIZADA} sozinha quando as vagas aprovadas igualam a quantidade de vagas
 * (RF17-A3).</p>
 */
public enum StatusOportunidade {
    ABERTA,
    FINALIZADA,
    CANCELADA;

    /**
     * @return {@code true} para os estados que não aceitam mais transição
     */
    public boolean isFinal() {
        return this == FINALIZADA || this == CANCELADA;
    }
}
