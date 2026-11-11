package com.example.WEG_Selection.notificacao.service;


import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.indicacao.event.AprendizAprovadoEvent;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;


import java.util.List;
import java.util.Map;


@Service
@RequiredArgsConstructor
@Slf4j
public class NotificacaoAprovacaoService {


    private final IndicacaoRepository indicacaoRepository;
    private final EmailService emailService;


    @Value("${weg-selection.notificacoes.email-contato:centroweg@weg.net}")
    private String emailContato;



    @Transactional(readOnly = true)
    public void notificarAprendizAprovado(Long indicacaoId) {
        var indicacao = indicacaoRepository.findById(indicacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Indicação não encontrada: " + indicacaoId
                ));


        var aprendiz = indicacao.getAprendiz();
        var turma = aprendiz.getTurma();
        var coordenador = turma == null ? null : turma.getCoordenador();
        var gestor = turma == null ? null : turma.getGestor();
        var unidade = turma == null ? null : turma.getUnidade();


        String emailAprendiz = aprendiz.getEmail();
        String emailCoordenador = coordenador == null ? null : coordenador.getEmail();


        if (emailAprendiz == null || emailAprendiz.isBlank()) {
            log.warn("Aprendiz {} sem e-mail cadastrado.", aprendiz.getId());
            return;
        }


        String numeroCadastro = valorOuPadrao(
                aprendiz.getMatricula(),
                aprendiz.getId() == null ? "A confirmar" : aprendiz.getId().toString()
        );
        String turno = turma == null || turma.getTurno() == null
                ? "A confirmar"
                : turma.getTurno().getRotulo();
        String gestorArea = gestor == null
                ? "A confirmar"
                : valorOuPadrao(gestor.getNome(), "A confirmar");
        // A data do primeiro dia na vaga ainda não existe neste ponto (a alocação vem depois); a data
        // de início do curso do aprendiz seria uma data passada e enganosa, então fica a confirmar.
        String dataInicio = "A confirmar pela coordenação";
        String fabrica = unidade == null
                ? "A confirmar"
                : valorOuPadrao(unidade.getNome(), "A confirmar");
        if (unidade != null && unidade.getCidade() != null && !unidade.getCidade().isBlank()) {
            fabrica += " - " + unidade.getCidade();
            if (unidade.getEstado() != null && !unidade.getEstado().isBlank()) {
                fabrica += "/" + unidade.getEstado();
            }
        }


        Map<String, ?> variaveis = Map.ofEntries(
                Map.entry("nomeAprendiz", valorOuPadrao(aprendiz.getNomeCompleto(), "Aprendiz")),
                Map.entry("numeroCadastro", numeroCadastro),
                Map.entry("turno", turno),
                Map.entry("gestorArea", gestorArea),
                Map.entry("dataInicio", dataInicio),
                Map.entry("predio", "A confirmar pela coordenação"),
                Map.entry("secao", "A confirmar pela coordenação"),
                Map.entry("fabrica", fabrica),
                Map.entry("horario", "A confirmar pela coordenação"),
                Map.entry("orientacoesVestimenta", "As orientações serão informadas pelo gestor da área."),
                Map.entry("emailContato", valorOuPadrao(emailContato, "centroweg@weg.net"))
        );


        List<String> copias = emailCoordenador == null || emailCoordenador.isBlank()
                ? List.of()
                : List.of(emailCoordenador);


        try {
            emailService.enviarEmailHtml(
                    List.of(emailAprendiz),
                    copias,
                    "Sua indicação foi aprovada - WEG Selection",
                    "aprendiz-aprovado.html",
                    variaveis
            );
        } catch (Exception exception) {
            log.error(
                    "Falha ao enviar notificação de aprovação da indicação {}.",
                    indicacaoId,
                    exception
            );
        }
    }


    /**
     * Reage à aprovação de um aprendiz: depois do commit, e em outra thread, recarrega a
     * indicação numa transação própria de leitura e envia o e-mail de aprovação.
     *
     * @param evento indicação recém-aprovada
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void aoAprovarAprendiz(AprendizAprovadoEvent evento) {
        try {
            notificarAprendizAprovado(evento.indicacaoId());
        } catch (Exception exception) {
            log.error("Falha ao notificar a aprovação da indicação {}.", evento.indicacaoId(), exception);
        }
    }


    private String valorOuPadrao(String valor, String padrao) {
        return valor == null || valor.isBlank() ? padrao : valor;
    }


}