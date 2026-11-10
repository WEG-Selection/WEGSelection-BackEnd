package com.example.WEG_Selection.notificacao.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Implementação de {@link NotificacaoService} que delega para os serviços especializados
 * de aprovação e de entrevista.
 *
 * <p>Apoia RF16-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Service
@RequiredArgsConstructor
public class NotificacaoServiceImpl implements NotificacaoService {

    private final NotificacaoAprovacaoService aprovacaoService;
    private final NotificacaoEntrevistaService entrevistaService;

    /**
     * {@inheritDoc}
     */
    @Override
    public void notificarAprendizAprovado(Long indicacaoId) {
        aprovacaoService.notificarAprendizAprovado(indicacaoId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void notificarEntrevistaAgendada(Long entrevistaId) {
        entrevistaService.notificarEntrevistaAgendada(entrevistaId);
    }
}
