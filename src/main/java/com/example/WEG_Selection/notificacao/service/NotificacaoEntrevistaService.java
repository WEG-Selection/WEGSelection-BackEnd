package com.example.WEG_Selection.notificacao.service;


import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.entrevista.event.EntrevistaAgendadaEvent;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.notificacao.config.NotificacaoProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;


import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;


/**
 * Envia ao aprendiz o e-mail de entrevista agendada.
 *
 * <p>O envio automático acontece quando o agendamento é confirmado: o
 * {@link EntrevistaAgendadaEvent} é tratado depois do commit e em outra thread, para que a
 * lentidão do SMTP não segure a requisição e nenhum e-mail saia se o agendamento der
 * rollback. Uma falha no envio é apenas registrada em log.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificacaoEntrevistaService {


    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH'h'mm");

    /** A data é mostrada no horário de Brasília, qualquer que seja o offset recebido ou o fuso do servidor. */
    private static final ZoneId FUSO_ENTREVISTA = ZoneId.of("America/Sao_Paulo");

    private static final String A_CONFIRMAR = "A confirmar";


    private final EntrevistaRepository entrevistaRepository;
    private final EmailService emailService;
    private final NotificacaoProperties propriedades;


    @Value("${weg-selection.notificacoes.email-contato:centroweg@weg.net}")
    private String emailContato;


    /**
     * Envia o e-mail de entrevista agendada de forma síncrona, para quem chama diretamente
     * (por exemplo, via {@link NotificacaoService}).
     *
     * @param entrevistaId identificador da entrevista
     * @throws RecursoNaoEncontradoException se a entrevista não existir
     */
    @Transactional(readOnly = true)
    public void notificarEntrevistaAgendada(Long entrevistaId) {
        enviar(entrevistaId);
    }


    /**
     * Reage ao agendamento de uma entrevista: depois do commit, e em outra thread, recarrega a
     * entrevista numa transação própria de leitura e envia o e-mail ao aprendiz.
     *
     * @param evento entrevista recém-agendada
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void aoAgendarEntrevista(EntrevistaAgendadaEvent evento) {
        try {
            enviar(evento.entrevistaId());
        } catch (Exception exception) {
            log.error("Falha ao notificar a entrevista {}.", evento.entrevistaId(), exception);
        }
    }


    private void enviar(Long entrevistaId) {
        Entrevista entrevista = entrevistaRepository.findById(entrevistaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Entrevista não encontrada: " + entrevistaId
                ));


        var aprendiz = entrevista.getIndicacao().getAprendiz();


        String emailAprendiz = aprendiz.getEmail();


        if (emailAprendiz == null || emailAprendiz.isBlank()) {
            log.warn("Aprendiz {} sem e-mail cadastrado.", aprendiz.getId());
            return;
        }


        String dataHorario = entrevista.getDataHora() == null
                ? A_CONFIRMAR
                : entrevista.getDataHora().atZoneSameInstant(FUSO_ENTREVISTA).format(FORMATO_DATA);


        // Entrevistador = gestor informado no agendamento; sem ele, cai para quem agendou.
        String agendadoPor = entrevista.getAgendadoPor() == null
                ? null
                : entrevista.getAgendadoPor().getNome();
        String entrevistador = valorOuPadrao(
                valorOuPadrao(entrevista.getGestor(), agendadoPor),
                A_CONFIRMAR
        );


        Map<String, ?> variaveis = Map.of(
                "nomeAprendiz", valorOuPadrao(aprendiz.getNomeCompleto(), "Aprendiz"),
                "dataEntrevista", dataHorario,
                "localEntrevista", valorOuPadrao(
                        entrevista.getLocalEntrevista(), A_CONFIRMAR
                ),
                "enderecoEntrevista", "Endereço a confirmar",
                "entrevistador", entrevistador,
                "observacoes", valorOuPadrao(
                        entrevista.getObservacao(),
                        "Nenhuma observação adicional."
                ),
                "emailContato", valorOuPadrao(emailContato, "centroweg@weg.net")
        );


        List<String> emailsRecepcao = propriedades.recepcao() == null
                ? List.of()
                : propriedades.recepcao().stream()
                .map(NotificacaoProperties.Contato::email)
                .filter(email -> email != null && !email.isBlank())
                .toList();


        try {
            emailService.enviarEmailHtml(
                    List.of(emailAprendiz),
                    emailsRecepcao,
                    "Entrevista agendada - WEG Selection",
                    "entrevista-agendada.html",
                    variaveis
            );
        } catch (Exception exception) {
            log.error(
                    "Falha ao enviar notificação de entrevista {}.",
                    entrevistaId,
                    exception
            );
        }
    }


    private String valorOuPadrao(String valor, String padrao) {
        return valor == null || valor.isBlank() ? padrao : valor;
    }
}