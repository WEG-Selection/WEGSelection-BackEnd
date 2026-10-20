package com.example.WEG_Selection.indicacao.model.enums;

/**
 * Estados da indicação conforme a máquina de estados da spec 005.
 *
 * <p>{@code APROVADA} é o único estado que permite alocação (RF17-A1). {@code APROVADA},
 * {@code REPROVADA} e {@code RETIRADA} são finais; a persistência é feita como texto
 * ({@code varchar(30)}) em {@code indicacao.status}.</p>
 *
 * <p>Atende RF14 e RF17 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
public enum StatusIndicacao {
    INDICADA,
    EM_ENTREVISTA,
    APROVADA,
    REPROVADA,
    RETIRADA
}
