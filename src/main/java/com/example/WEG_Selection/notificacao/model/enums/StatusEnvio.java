package com.example.WEG_Selection.notificacao.model.enums;

/**
 * Status do envio de uma notificação para um destinatário.
 *
 * <p>Apoia RF16-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
public enum StatusEnvio {
    /** Envio ainda não realizado. */
    PENDENTE,
    /** Envio concluído com sucesso. */
    ENVIADO,
    /** Falha no envio. */
    FALHA
}
