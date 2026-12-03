package com.example.WEG_Selection.notificacao.service;


import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;


/**
 * Monta e envia os e-mails de resultado da entrevista: aprovação (com cópia para o
 * coordenador da turma) e reprovação (somente para o aprendiz).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificacaoAprovacaoService {


    private final IndicacaoRepository indicacaoRepository;
    private final OportunidadeRepository oportunidadeRepository;
    private final EmailService emailService;


    @Value("${weg-selection.notificacoes.email-contato:centroweg@weg.net}")
    private String emailContato;


    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    /** Mês abreviado do "calendário" dos e-mails novos (PR #346). */
    private static final String[] MESES = {"JAN", "FEV", "MAR", "ABR", "MAI", "JUN",
            "JUL", "AGO", "SET", "OUT", "NOV", "DEZ"};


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
        String dataInicio = aprendiz.getDataInicioCurso() != null
                ? aprendiz.getDataInicioCurso().format(FORMATO_DATA)
                : turma != null && turma.getDataInicio() != null
                ? turma.getDataInicio().format(FORMATO_DATA)
                : "A confirmar";
        // Pedido da stakeholder: o e-mail diz para qual vaga o aprendiz foi selecionado.
        String vaga = tituloDaVaga(indicacao.getOportunidadeId());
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
                Map.entry("vaga", vaga),
                Map.entry("numeroCadastro", numeroCadastro),
                Map.entry("turno", turno),
                Map.entry("gestorArea", gestorArea),
                Map.entry("dataInicio", dataInicio),
                // "Calendário" do template novo: dia e mês do início (sem data: "--").
                Map.entry("diaInicio", turma == null || turma.getDataInicio() == null
                        ? "--" : String.format("%02d", turma.getDataInicio().getDayOfMonth())),
                Map.entry("mesInicio", turma == null || turma.getDataInicio() == null
                        ? "--" : MESES[turma.getDataInicio().getMonthValue() - 1]),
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
     * Avisa o aprendiz de que não foi selecionado para a vaga da indicação.
     * Falhas de envio são registradas em log.
     *
     * @param indicacaoId identificador da indicação reprovada
     * @throws RecursoNaoEncontradoException se a indicação não existir
     */
    @Transactional(readOnly = true)
    public void notificarAprendizReprovado(Long indicacaoId) {
        var indicacao = indicacaoRepository.findById(indicacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Indicação não encontrada: " + indicacaoId
                ));

        var aprendiz = indicacao.getAprendiz();
        String emailAprendiz = aprendiz.getEmail();

        if (emailAprendiz == null || emailAprendiz.isBlank()) {
            log.warn("Aprendiz {} sem e-mail cadastrado.", aprendiz.getId());
            return;
        }

        String vaga = tituloDaVaga(indicacao.getOportunidadeId());

        Map<String, ?> variaveis = Map.of(
                "nomeAprendiz", valorOuPadrao(aprendiz.getNomeCompleto(), "Aprendiz"),
                "vaga", vaga,
                "emailContato", valorOuPadrao(emailContato, "centroweg@weg.net")
        );

        try {
            emailService.enviarEmailHtml(
                    List.of(emailAprendiz.trim()),
                    List.of(),
                    "Retorno do processo seletivo - WEG Selection",
                    "aprendiz-reprovado.html",
                    variaveis
            );
        } catch (Exception exception) {
            log.error(
                    "Falha ao enviar notificação de reprovação da indicação {}.",
                    indicacaoId,
                    exception
            );
        }
    }


    private String valorOuPadrao(String valor, String padrao) {
        return valor == null || valor.isBlank() ? padrao : valor;
    }



    /**
     * Título da oportunidade da indicação, usado nos e-mails de resultado.
     *
     * @param oportunidadeId id da oportunidade (pode ser nulo)
     * @return o título, ou "Programa de Aprendizagem WEG" se não houver
     */
    private String tituloDaVaga(Long oportunidadeId) {
        return oportunidadeId == null
                ? "Programa de Aprendizagem WEG"
                : oportunidadeRepository.findById(oportunidadeId)
                .map(Oportunidade::getTitulo)
                .filter(titulo -> titulo != null && !titulo.isBlank())
                .orElse("Programa de Aprendizagem WEG");
    }
}