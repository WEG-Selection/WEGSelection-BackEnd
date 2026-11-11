package com.example.WEG_Selection.notificacao.service;

import com.example.WEG_Selection.oportunidade.event.OportunidadeCadastradaEvent;
import com.example.WEG_Selection.turma.model.enums.Turno;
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
 * Avisa os coordenadores atribuídos quando uma nova oportunidade é cadastrada.
 *
 * <p>Envia um e-mail por coordenador (saudação personalizada), somente depois do commit do
 * cadastro e em outra thread. Uma falha com um destinatário é registrada em log e não
 * impede os demais nem desfaz o cadastro.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificacaoOportunidadeService {

    private static final String ASSUNTO = "Nova oportunidade disponível - WEG Selection";
    private static final String TEMPLATE = "nova-oportunidade.html";
    private static final String A_CONFIRMAR = "A confirmar";
    private static final String EMAIL_CONTATO_PADRAO = "centroweg@weg.net";

    private final EmailService emailService;

    @Value("${weg-selection.notificacoes.email-contato:" + EMAIL_CONTATO_PADRAO + "}")
    private String emailContato;

    /**
     * Reage ao cadastro de uma oportunidade enviando o e-mail a cada coordenador atribuído.
     *
     * @param evento dados da oportunidade e dos coordenadores a notificar
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void notificarOportunidadeCadastrada(OportunidadeCadastradaEvent evento) {
        List<OportunidadeCadastradaEvent.Destinatario> coordenadores = evento.coordenadores();

        if (coordenadores == null || coordenadores.isEmpty()) {
            log.warn("Oportunidade {} sem coordenadores atribuídos; e-mail não enviado.",
                    evento.oportunidadeId());
            return;
        }

        for (OportunidadeCadastradaEvent.Destinatario coordenador : coordenadores) {
            if (coordenador.email() == null || coordenador.email().isBlank()) {
                log.warn("Coordenador {} sem e-mail; oportunidade {} não notificada a ele.",
                        coordenador.nome(), evento.oportunidadeId());
                continue;
            }

            // O template usa a chave "nomeAprendiz" na saudação; aqui ela recebe o nome do coordenador.
            Map<String, ?> variaveis = Map.of(
                    "nomeAprendiz", valorOuPadrao(coordenador.nome(), "Coordenador"),
                    "vaga", valorOuPadrao(evento.titulo(), "Nova oportunidade"),
                    "turno", rotuloTurno(evento.turno()),
                    "local", valorOuPadrao(evento.localTrabalho(), A_CONFIRMAR),
                    "gestorArea", A_CONFIRMAR,
                    "emailContato", valorOuPadrao(emailContato, EMAIL_CONTATO_PADRAO)
            );

            try {
                emailService.enviarEmailHtml(
                        List.of(coordenador.email()),
                        List.of(),
                        ASSUNTO,
                        TEMPLATE,
                        variaveis
                );
            } catch (Exception exception) {
                log.error("Falha ao notificar o coordenador {} sobre a oportunidade {}.",
                        coordenador.email(), evento.oportunidadeId(), exception);
            }
        }
    }

    /** Converte MANHA_TARDE em "Manhã/Tarde"; valores fora do enum são mantidos como vieram. */
    private String rotuloTurno(String turno) {
        if (turno == null || turno.isBlank()) {
            return A_CONFIRMAR;
        }
        try {
            return Turno.valueOf(turno.trim()).getRotulo();
        } catch (IllegalArgumentException exception) {
            return turno;
        }
    }

    private String valorOuPadrao(String valor, String padrao) {
        return valor == null || valor.isBlank() ? padrao : valor;
    }
}