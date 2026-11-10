package com.example.WEG_Selection.notificacao.model.enums;

/**
 * Status consolidado de uma notificação considerando todos os destinatários.
 *
 * <p>Apoia RF16-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
public enum StatusNotificacao {
    /** Notificação ainda não enviada. */
    PENDENTE,
    /** Todos os envios concluídos com sucesso. */
    ENVIADA,
    /** Parte dos envios concluída com sucesso. */
    PARCIALMENTE_ENVIADA,
    /** Todos os envios falharam. */
    FALHA
}
