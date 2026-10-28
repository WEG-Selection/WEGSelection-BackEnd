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


    private String valorOuPadrao(String valor, String padrao) {
        return valor == null || valor.isBlank() ? padrao : valor;
    }
}