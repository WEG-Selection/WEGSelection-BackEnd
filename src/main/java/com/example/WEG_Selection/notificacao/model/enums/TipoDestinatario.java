package com.example.WEG_Selection.notificacao.model.enums;

/**
 * Papel do destinatário no e-mail: destinatário principal ({@code TO}) ou cópia ({@code CC}).
 *
 * <p>Apoia RF16-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
public enum TipoDestinatario {
    /** Destinatário principal. */
    TO,
    /** Destinatário em cópia. */
    CC
}
