package com.example.WEG_Selection.notificacao.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.Executor;

/**
 * Agenda o envio das notificações para depois do commit e o executa em segundo plano.
 *
 * <p>Regras aplicadas a todos os e-mails:</p>
 * <ul>
 *     <li>se houver transação ativa, o envio só acontece após o commit; se a transação
 *     for desfeita, nenhum e-mail é enviado;</li>
 *     <li>o envio roda no executor de tarefas do Spring, para não atrasar a resposta da
 *     API (o SMTP do Gmail pode levar alguns segundos por mensagem);</li>
 *     <li>qualquer falha é registrada em log e nunca afeta a operação de negócio.</li>
 * </ul>
 */
@Service
@Slf4j
public class NotificacaoServiceImpl implements NotificacaoService {

    private final NotificacaoAprovacaoService aprovacaoService;
    private final NotificacaoEntrevistaService entrevistaService;
    private final NotificacaoOportunidadeService oportunidadeService;
    private final NotificacaoUsuarioService usuarioService;
    private final Executor executor;

    /**
     * Cria o serviço com os disparadores de cada tipo de e-mail.
     *
     * @param aprovacaoService    e-mails de aprovação e reprovação
     * @param entrevistaService   e-mail de entrevista agendada
     * @param oportunidadeService e-mail de nova oportunidade
     * @param usuarioService      e-mail de apresentação para novos usuários
     * @param executor            executor de tarefas configurado pelo Spring Boot
     */
    public NotificacaoServiceImpl(
            NotificacaoAprovacaoService aprovacaoService,
            NotificacaoEntrevistaService entrevistaService,
            NotificacaoOportunidadeService oportunidadeService,
            NotificacaoUsuarioService usuarioService,
            @Qualifier("applicationTaskExecutor") Executor executor
    ) {
        this.aprovacaoService = aprovacaoService;
        this.entrevistaService = entrevistaService;
        this.oportunidadeService = oportunidadeService;
        this.usuarioService = usuarioService;
        this.executor = executor;
    }

    @Override
    public void notificarAprendizAprovado(Long indicacaoId) {
        executarAposCommit("aprovação da indicação " + indicacaoId,
                () -> aprovacaoService.notificarAprendizAprovado(indicacaoId));
    }

    @Override
    public void notificarAprendizReprovado(Long indicacaoId) {
        executarAposCommit("reprovação da indicação " + indicacaoId,
                () -> aprovacaoService.notificarAprendizReprovado(indicacaoId));
    }

    @Override
    public void notificarEntrevistaAgendada(Long entrevistaId) {
        executarAposCommit("entrevista agendada " + entrevistaId,
                () -> entrevistaService.notificarEntrevistaAgendada(entrevistaId));
    }

    @Override
    public void notificarNovaOportunidade(Long oportunidadeId) {
        executarAposCommit("nova oportunidade " + oportunidadeId,
                () -> oportunidadeService.notificarNovaOportunidade(oportunidadeId));
    }

    @Override
    public void notificarUsuarioCadastrado(Long usuarioId, String senhaInicial) {
        executarAposCommit("cadastro do usuário " + usuarioId,
                () -> usuarioService.notificarUsuarioCadastrado(usuarioId, senhaInicial));
    }

    /**
     * Executa a ação após o commit da transação atual (ou imediatamente, se não houver
     * transação), sempre em segundo plano e sem propagar exceções.
     *
     * @param descricao descrição curta usada no log, sem dados pessoais
     * @param acao      envio a executar
     */
    private void executarAposCommit(String descricao, Runnable acao) {
        Runnable envioSeguro = () -> {
            try {
                acao.run();
            } catch (Exception exception) {
                log.error("Falha ao enviar notificação de {}.", descricao, exception);
            }
        };

        Runnable agendarEnvio = () -> {
            try {
                executor.execute(envioSeguro);
            } catch (Exception exception) {
                log.error("Não foi possível agendar a notificação de {}.", descricao, exception);
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    agendarEnvio.run();
                }
            });
        } else {
            agendarEnvio.run();
        }
    }
}
