package com.example.WEG_Selection.oportunidade.model.enums;

import lombok.Getter;

@Getter
public enum TurnoOportunidade {
    PRIMEIRO_TURNO("1° TURNO"),
    SEGUNDO_TURNO("2° TURNO"),
    HORARIO_NORMAL("HORÁRIO NORMAL"),
    TERCEIRO_TURNO("3° TURNO");

    /**
     * -- GETTER --
     *  Rótulo legível do turno para exibição ao usuário (ex.: "1° TURNO").
     *
     * @return rótulo de exibição do turnoOportunidade
     */
    private final String rotulo;

    TurnoOportunidade(String rotulo) {
        this.rotulo = rotulo;
    }

}
