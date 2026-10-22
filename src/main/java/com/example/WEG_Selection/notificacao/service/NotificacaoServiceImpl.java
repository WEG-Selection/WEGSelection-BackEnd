
package com.example.WEG_Selection.notificacao.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificacaoServiceImpl implements NotificacaoService {

    private final NotificacaoAprovacaoService aprovacaoService;
    private final NotificacaoEntrevistaService entrevistaService;

    @Override
    public void notificarAprendizAprovado(Long indicacaoId) {
        aprovacaoService.notificarAprendizAprovado(indicacaoId);
    }

    @Override
    public void notificarEntrevistaAgendada(Long entrevistaId) {
        entrevistaService.notificarEntrevistaAgendada(entrevistaId);
    }
}
