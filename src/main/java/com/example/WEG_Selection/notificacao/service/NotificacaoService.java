package com.example.WEG_Selection.notificacao.service;

/**
 * Porta de notificações do fluxo de indicações e entrevistas. Abstrai o envio para que os
 * serviços de domínio dependam apenas desta interface.
 *
 * <p>Apoia RF16-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
public interface NotificacaoService {

    /**
     * Notifica o aprendiz de uma indicação aprovada.
     *
     * @param indicacaoId identificador da indicação
     */
    void notificarAprendizAprovado(Long indicacaoId);

    /**
     * Notifica o aprendiz sobre uma entrevista agendada.
     *
     * @param entrevistaId identificador da entrevista
     */
    void notificarEntrevistaAgendada(Long entrevistaId);
}
