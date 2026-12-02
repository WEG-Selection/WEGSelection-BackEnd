package com.example.WEG_Selection.notificacao.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.notificacao.config.NotificacaoProperties;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Monta e envia o e-mail de entrevista agendada.
 *
 * <p>O e-mail traz o título da vaga, o gestor responsável pela vaga na fábrica e quem
 * conduz a entrevista.</p>
 *
 * <p>Destinatário principal: o aprendiz. Em cópia: o coordenador vinculado à turma do
 * aprendiz (ou, na falta dele, o coordenador que fez a indicação) e os contatos da
 * recepção do CentroWEG configurados em {@code weg-selection.notificacoes.recepcao}.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificacaoEntrevistaService {

    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH'h'mm");
    /** Mês abreviado do "calendário" dos e-mails novos (PR #346). */
    private static final String[] MESES = {"JAN", "FEV", "MAR", "ABR", "MAI", "JUN",
            "JUL", "AGO", "SET", "OUT", "NOV", "DEZ"};

    private static final String A_CONFIRMAR = "A confirmar";
    private static final String VAGA_PADRAO = "Programa de Aprendizagem WEG";

    private final EntrevistaRepository entrevistaRepository;
    private final OportunidadeRepository oportunidadeRepository;
    private final EmailService emailService;
    private final NotificacaoProperties propriedades;

    @Value("${weg-selection.notificacoes.email-contato:centroweg@weg.net}")
    private String emailContato;

    /**
     * Envia ao aprendiz os dados da entrevista, com cópia para o coordenador da turma e
     * para a recepção do CentroWEG. Falhas de envio são registradas em log.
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

        Indicacao indicacao = entrevista.getIndicacao();
        var aprendiz = indicacao.getAprendiz();
        String emailAprendiz = aprendiz.getEmail();

        if (!temTexto(emailAprendiz)) {
            log.warn("Aprendiz {} sem e-mail cadastrado; entrevista {} não notificada.",
                    aprendiz.getId(), entrevistaId);
            return;
        }

        String dataHorario = entrevista.getDataHora() == null
                ? A_CONFIRMAR
                : entrevista.getDataHora().format(FORMATO_DATA);

        Optional<Oportunidade> oportunidade = indicacao.getOportunidadeId() == null
                ? Optional.empty()
                : oportunidadeRepository.findById(indicacao.getOportunidadeId());

        String gestorVaga = oportunidade
                .map(Oportunidade::getResponsavelNome)
                .filter(this::temTexto)
                .orElse(A_CONFIRMAR);

        // Quem conduz a entrevista: o gestor informado no agendamento; sem ele, quem agendou.
        String entrevistador = temTexto(entrevista.getGestor())
                ? entrevista.getGestor()
                : entrevista.getAgendadoPor() == null ? A_CONFIRMAR : entrevista.getAgendadoPor().getNome();

        Map<String, ?> variaveis = Map.ofEntries(
                Map.entry("nomeAprendiz", valorOuPadrao(aprendiz.getNomeCompleto(), "Aprendiz")),
                Map.entry("vaga", oportunidade.map(Oportunidade::getTitulo).filter(this::temTexto).orElse(VAGA_PADRAO)),
                Map.entry("gestorVaga", gestorVaga),
                Map.entry("dataEntrevista", dataHorario),
                // "Calendário" do template novo: dia e mês da entrevista (sem data: "--").
                Map.entry("diaEntrevista", entrevista.getDataHora() == null
                        ? "--" : String.format("%02d", entrevista.getDataHora().getDayOfMonth())),
                Map.entry("mesEntrevista", entrevista.getDataHora() == null
                        ? "--" : MESES[entrevista.getDataHora().getMonthValue() - 1]),
                Map.entry("localEntrevista", valorOuPadrao(entrevista.getLocalEntrevista(), A_CONFIRMAR)),
                Map.entry("enderecoEntrevista", "Em caso de dúvidas sobre o local, procure a recepção do CentroWEG."),
                Map.entry("entrevistador", valorOuPadrao(entrevistador, A_CONFIRMAR)),
                Map.entry("observacoes", valorOuPadrao(entrevista.getObservacao(), "Nenhuma observação adicional.")),
                Map.entry("emailContato", valorOuPadrao(emailContato, "centroweg@weg.net"))
        );

        try {
            emailService.enviarEmailHtml(
                    List.of(emailAprendiz.trim()),
                    montarCopias(emailAprendiz, coordenadorResponsavel(indicacao)),
                    "Entrevista agendada - WEG Selection",
                    "entrevista-agendada.html",
                    variaveis
            );
        } catch (Exception exception) {
            log.error("Falha ao enviar notificação de entrevista {}.", entrevistaId, exception);
        }
    }

    /**
     * Coordenador vinculado à turma do aprendiz; se a turma não tiver coordenador, usa o
     * coordenador que registrou a indicação.
     *
     * @param indicacao indicação da entrevista
     * @return coordenador responsável, ou {@code null}
     */
    private Usuario coordenadorResponsavel(Indicacao indicacao) {
        var turma = indicacao.getAprendiz().getTurma();
        if (turma != null && turma.getCoordenador() != null) {
            return turma.getCoordenador();
        }
        return indicacao.getCoordenador();
    }

    /**
     * Junta coordenador e recepção, sem repetir endereços e sem copiar o próprio aprendiz.
     *
     * @param emailAprendiz e-mail do destinatário principal
     * @param coordenador   coordenador responsável, ou {@code null}
     * @return lista de e-mails em cópia
     */
    private List<String> montarCopias(String emailAprendiz, Usuario coordenador) {
        Set<String> copias = new LinkedHashSet<>();

        if (coordenador != null && temTexto(coordenador.getEmail())) {
            copias.add(coordenador.getEmail().trim());
        }

        if (propriedades.recepcao() != null) {
            propriedades.recepcao().stream()
                    .map(NotificacaoProperties.Contato::email)
                    .filter(this::temTexto)
                    .map(String::trim)
                    .forEach(copias::add);
        }

        copias.removeIf(email -> email.equalsIgnoreCase(emailAprendiz.trim()));
        return new ArrayList<>(copias);
    }

    private boolean temTexto(String valor) {
        return valor != null && !valor.isBlank();
    }

    private String valorOuPadrao(String valor, String padrao) {
        return valor == null || valor.isBlank() ? padrao : valor;
    }
}
