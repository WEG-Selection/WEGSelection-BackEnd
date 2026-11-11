package com.example.WEG_Selection.notificacao.service;

import com.example.WEG_Selection.usuario.event.UsuarioCadastradoEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.Map;

/**
 * Envia o e-mail de apresentação do WEG Selection a todo colaborador recém-cadastrado.
 *
 * <p>O envio só acontece depois do commit do cadastro (se o cadastro der rollback, nada é
 * enviado) e em outra thread, para que a lentidão do SMTP não segure a requisição. Uma
 * falha no envio é apenas registrada em log e nunca desfaz o cadastro.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificacaoUsuarioService {

    private static final String ASSUNTO = "Conheça o WEG Selection";
    private static final String TEMPLATE = "apresentacao-weg-selection.html";
    private static final String EMAIL_CONTATO_PADRAO = "centroweg@weg.net";

    private final EmailService emailService;

    @Value("${weg-selection.notificacoes.email-contato:" + EMAIL_CONTATO_PADRAO + "}")
    private String emailContato;

    /**
     * Reage ao cadastro de um colaborador enviando o e-mail de apresentação.
     *
     * @param evento dados do usuário recém-cadastrado
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void notificarUsuarioCadastrado(UsuarioCadastradoEvent evento) {
        if (evento.email() == null || evento.email().isBlank()) {
            log.warn("Usuário {} sem e-mail; apresentação não enviada.", evento.usuarioId());
            return;
        }

        Map<String, ?> variaveis = Map.of(
                "nomeDestinatario", evento.nome(),
                "emailContato", emailContato == null || emailContato.isBlank()
                        ? EMAIL_CONTATO_PADRAO
                        : emailContato
        );

        try {
            emailService.enviarEmailHtml(
                    List.of(evento.email()),
                    List.of(),
                    ASSUNTO,
                    TEMPLATE,
                    variaveis
            );
            log.info("E-mail de apresentação enviado ao usuário {}.", evento.usuarioId());
        } catch (Exception exception) {
            log.error("Falha ao enviar e-mail de apresentação ao usuário {}.",
                    evento.usuarioId(), exception);
        }
    }
}