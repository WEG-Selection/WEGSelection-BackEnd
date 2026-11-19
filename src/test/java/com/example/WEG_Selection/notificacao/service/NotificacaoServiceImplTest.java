package com.example.WEG_Selection.notificacao.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.Executor;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Disparo das notificações por {@link NotificacaoServiceImpl}: envio somente após o
 * commit, nada enviado em rollback e falhas que não chegam à operação de negócio.
 * O executor roda a tarefa na mesma thread para o teste ser determinístico.
 */
@DisplayName("NotificacaoServiceImpl · envio após o commit")
class NotificacaoServiceImplTest {

    private NotificacaoAprovacaoService aprovacaoService;
    private NotificacaoEntrevistaService entrevistaService;
    private NotificacaoOportunidadeService oportunidadeService;
    private NotificacaoUsuarioService usuarioService;
    private NotificacaoServiceImpl notificacaoService;

    @BeforeEach
    void prepararServico() {
        aprovacaoService = mock(NotificacaoAprovacaoService.class);
        entrevistaService = mock(NotificacaoEntrevistaService.class);
        oportunidadeService = mock(NotificacaoOportunidadeService.class);
        usuarioService = mock(NotificacaoUsuarioService.class);
        Executor executorNaMesmaThread = Runnable::run;

        notificacaoService = new NotificacaoServiceImpl(
                aprovacaoService, entrevistaService, oportunidadeService, usuarioService,
                executorNaMesmaThread);
    }

    @AfterEach
    void limparTransacao() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    @DisplayName("CT-NOT-01 · sem transação ativa, a notificação é enviada na hora")
    void semTransacao_enviaImediatamente() {
        // Quando
        notificacaoService.notificarEntrevistaAgendada(10L);

        // Então
        verify(entrevistaService).notificarEntrevistaAgendada(10L);
    }

    @Test
    @DisplayName("CT-NOT-02 · com transação ativa, o envio espera o commit")
    void comTransacao_enviaSomenteAposCommit() {
        // Dado
        TransactionSynchronizationManager.initSynchronization();

        // Quando
        notificacaoService.notificarNovaOportunidade(5L);

        // Então: nada enviado antes do commit
        verify(oportunidadeService, never()).notificarNovaOportunidade(5L);

        // Quando: a transação é confirmada
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(TransactionSynchronization::afterCommit);

        // Então
        verify(oportunidadeService).notificarNovaOportunidade(5L);
    }

    @Test
    @DisplayName("CT-NOT-03 · transação desfeita não envia e-mail")
    void transacaoDesfeita_naoEnvia() {
        // Dado
        TransactionSynchronizationManager.initSynchronization();
        notificacaoService.notificarUsuarioCadastrado(3L, "Senha@Ficticia1");

        // Quando: rollback (só afterCompletion, sem afterCommit)
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(sincronizacao -> sincronizacao.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

        // Então
        verify(usuarioService, never()).notificarUsuarioCadastrado(3L, "Senha@Ficticia1");
    }

    @Test
    @DisplayName("CT-NOT-04 · falha no envio não é propagada para quem chamou")
    void falhaNoEnvio_naoPropaga() {
        // Dado
        doThrow(new IllegalStateException("SMTP fora do ar"))
                .when(aprovacaoService).notificarAprendizReprovado(7L);

        // Quando / Então
        assertThatCode(() -> notificacaoService.notificarAprendizReprovado(7L))
                .doesNotThrowAnyException();
        verify(aprovacaoService).notificarAprendizReprovado(7L);
    }

    @Test
    @DisplayName("CT-NOT-05 · aprovação e reprovação chamam o serviço de resultado")
    void resultado_delegaParaServicoDeAprovacao() {
        // Quando
        notificacaoService.notificarAprendizAprovado(1L);
        notificacaoService.notificarAprendizReprovado(2L);

        // Então
        verify(aprovacaoService).notificarAprendizAprovado(1L);
        verify(aprovacaoService).notificarAprendizReprovado(2L);
    }
}
