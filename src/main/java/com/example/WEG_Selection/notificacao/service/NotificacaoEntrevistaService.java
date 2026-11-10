package com.example.WEG_Selection.notificacao.service;


import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.notificacao.config.NotificacaoProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;


/**
 * Monta e envia a notificação de entrevista agendada para o aprendiz, com cópia para os
 * contatos da recepção configurados.
 *
 * <p>Apoia RF16-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificacaoEntrevistaService {


    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH'h'mm");


    private final EntrevistaRepository entrevistaRepository;
    private final EmailService emailService;
    private final NotificacaoProperties propriedades;


    @Value("${weg-selection.notificacoes.email-contato:centroweg@weg.net}")
    private String emailContato;


    /**
     * Notifica por e-mail o aprendiz sobre a entrevista agendada. A ausência de e-mail do
     * aprendiz apenas registra um aviso no log.
     *
     * @param entrevistaId identificador da entrevista
     * @throws RecursoNaoEncontradoException se a entrevista não existir
     */
    @Transactional(readOnly = true)
    public void notificarEntrevistaAgendada(Long entrevistaId) {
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
                ? "A confirmar"
                : entrevista.getDataHora().format(FORMATO_DATA);


        String entrevistador = entrevista.getAgendadoPor() == null
                ? "A confirmar"
                : entrevista.getAgendadoPor().getNome();


        Map<String, ?> variaveis = Map.of(
                "nomeAprendiz", aprendiz.getNomeCompleto(),
                "dataEntrevista", dataHorario,
                "localEntrevista", valorOuPadrao(
                        entrevista.getLocalEntrevista(), "A confirmar"
                ),
                "enderecoEntrevista", "Endereço a confirmar",
                "entrevistador", valorOuPadrao(
                        entrevistador, "A confirmar"
                ),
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


    /**
     * Devolve o valor informado ou o padrão quando o valor estiver vazio.
     *
     * @param valor  valor de entrada
     * @param padrao valor padrão
     * @return valor preenchido ou padrão
     */
    private String valorOuPadrao(String valor, String padrao) {
        return valor == null || valor.isBlank() ? padrao : valor;
    }
}