package com.example.WEG_Selection.notificacao.model.enums;

/**
 * Origem do destinatário de uma notificação: usuário do sistema, aprendiz ou contato
 * externo.
 *
 * <p>Apoia RF16-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
public enum OrigemDestinatario {
    /** Usuário cadastrado no sistema. */
    USUARIO,
    /** Aprendiz cadastrado. */
    APRENDIZ,
    /** Contato externo sem cadastro. */
    CONTATO_EXTERNO
}
