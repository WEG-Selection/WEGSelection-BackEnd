package com.example.WEG_Selection.aprendiz.service;

import com.example.WEG_Selection.aprendiz.dto.processo.AprendizProcessoDTO;
import com.example.WEG_Selection.aprendiz.dto.processo.CompetenciaContagemDTO;
import com.example.WEG_Selection.aprendiz.dto.processo.ConversaVagasInteresseDTO;
import com.example.WEG_Selection.aprendiz.dto.processo.HistoricoProcessoItemDTO;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.AreaInteresse;
import com.example.WEG_Selection.aprendiz.model.enums.SituacaoProcessoAprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.conversa.model.Conversa;
import com.example.WEG_Selection.conversa.repository.ConversaRepository;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Visão do autor do processo sobre os aprendizes que estão para se formar: todos os
 * cursos (sem recorte por turma), a situação de cada um no processo e um resumo com
 * áreas de interesse, competências marcadas nas conversas, o histórico de indicações e
 * entrevistas e a última conversa "Vagas de interesse" completa (RF22-A6). Não expõe
 * notas, CPF nem o texto das outras conversas.
 *
 * <p>Só leitura: nada é gravado. As consultas são feitas em lote (uma por tipo de dado),
 * sem uma consulta por aprendiz.</p>
 *
 * <p>Atende RF22-A1 a RF22-A6 (specs/008-aprendizes-do-autor-do-processo).</p>
 */
@Service
@RequiredArgsConstructor
public class AprendizProcessoService {

    /** Janela de formatura considerada: hoje até hoje + 120 dias (mesma regra da indicação). */
    public static final int DIAS_ATE_A_FORMATURA = 120;

    /**
     * Título (assunto) da conversa em que o coordenador pergunta ao aprendiz as vagas de
     * interesse. É uma das opções do título da conversa no front.
     */
    public static final String ASSUNTO_VAGAS_INTERESSE = "Vagas de interesse";

    /**
     * Assuntos aceitos como "Vagas de interesse", em minúsculas: o título oficial e a forma
     * "Vagas Interesse", usada nas conversas já cadastradas (RF22-A6).
     */
    public static final List<String> ASSUNTOS_VAGAS_INTERESSE = List.of("vagas de interesse", "vagas interesse");

    private final AprendizRepository aprendizRepository;
    private final com.example.WEG_Selection.indicacao.repository.IndicacaoRepository indicacaoRepository;
    private final EntrevistaRepository entrevistaRepository;
    private final OportunidadeRepository oportunidadeRepository;
    private final ConversaRepository conversaRepository;
    private final EscopoService escopoService;

    /**
     * Lista os aprendizes ativos que se formam entre hoje e os próximos 120 dias, ordenados
     * pela formatura mais próxima e depois pelo nome. Quem lê todos os aprendizes (autor do
     * processo, gestão e administrador) recebe todos os cursos; o coordenador recebe só os
     * cursos do seu escopo (constituição, regra 2).
     *
     * @param usuario usuário autenticado
     * @return aprendizes com situação e resumo do processo
     */
    @Transactional(readOnly = true)
    public List<AprendizProcessoDTO> listar(Usuario usuario) {
        LocalDate hoje = LocalDate.now();
        List<Aprendiz> aprendizes = filtrarPorEscopo(
                aprendizRepository.findAtivosComFormaturaEntre(hoje, hoje.plusDays(DIAS_ATE_A_FORMATURA)),
                usuario);
        if (aprendizes.isEmpty()) {
            return List.of();
        }

        Set<Long> aprendizIds = aprendizes.stream().map(Aprendiz::getId).collect(Collectors.toSet());

        Map<Long, List<Indicacao>> indicacoesPorAprendiz = indicacaoRepository.findByAprendizIdIn(aprendizIds)
                .stream()
                .collect(Collectors.groupingBy(indicacao -> indicacao.getAprendiz().getId()));

        Set<Long> indicacaoIds = indicacoesPorAprendiz.values().stream()
                .flatMap(List::stream).map(Indicacao::getId).collect(Collectors.toSet());
        Map<Long, Entrevista> entrevistaPorIndicacao = indicacaoIds.isEmpty() ? Map.of()
                : entrevistaRepository.findByIndicacaoIdIn(indicacaoIds).stream()
                .collect(Collectors.toMap(e -> e.getIndicacao().getId(), Function.identity(),
                        AprendizProcessoService::maisRecente));

        Set<Long> oportunidadeIds = indicacoesPorAprendiz.values().stream()
                .flatMap(List::stream).map(Indicacao::getOportunidadeId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Oportunidade> oportunidades = oportunidadeIds.isEmpty() ? Map.of()
                : oportunidadeRepository.findAllById(oportunidadeIds).stream()
                .collect(Collectors.toMap(Oportunidade::getId, Function.identity()));

        Map<Long, List<CompetenciaContagemDTO>> competencias = contarCompetencias(aprendizIds);
        Map<Long, ConversaVagasInteresseDTO> conversasVagas = ultimaConversaVagasInteresse(aprendizIds);

        return aprendizes.stream()
                .map(aprendiz -> paraDTO(aprendiz, hoje,
                        indicacoesPorAprendiz.getOrDefault(aprendiz.getId(), List.of()),
                        entrevistaPorIndicacao, oportunidades,
                        competencias.getOrDefault(aprendiz.getId(), List.of()),
                        conversasVagas.get(aprendiz.getId())))
                .sorted(Comparator.comparing(AprendizProcessoDTO::dataFormatura)
                        .thenComparing(AprendizProcessoDTO::nome, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
    }

    private List<Aprendiz> filtrarPorEscopo(List<Aprendiz> aprendizes, Usuario usuario) {
        if (escopoService.leTodosOsAprendizes(usuario)) {
            return aprendizes;
        }
        Set<Long> cursoIds = escopoService.cursoIdsNoEscopo(usuario);
        return aprendizes.stream()
                .filter(aprendiz -> aprendiz.getTurma() != null
                        && aprendiz.getTurma().getCurso() != null
                        && cursoIds.contains(aprendiz.getTurma().getCurso().getId()))
                .toList();
    }

    private Map<Long, List<CompetenciaContagemDTO>> contarCompetencias(Set<Long> aprendizIds) {
        Map<Long, List<CompetenciaContagemDTO>> porAprendiz = new HashMap<>();
        for (Object[] linha : conversaRepository.contarCompetenciasPorAprendiz(aprendizIds)) {
            Long aprendizId = (Long) linha[0];
            String nome = (String) linha[1];
            long quantidade = ((Number) linha[2]).longValue();
            porAprendiz.computeIfAbsent(aprendizId, id -> new ArrayList<>())
                    .add(new CompetenciaContagemDTO(nome, quantidade));
        }
        porAprendiz.values().forEach(lista -> lista.sort(
                Comparator.comparingLong(CompetenciaContagemDTO::quantidade).reversed()
                        .thenComparing(CompetenciaContagemDTO::nome, String::compareToIgnoreCase)));
        return porAprendiz;
    }

    /**
     * Última conversa "Vagas de interesse" de cada aprendiz. Exceção à
     * constituição, regra 4, validada com a stakeholder: só esta conversa sai para o autor
     * do processo, com o texto completo (RF22-A6).
     */
    private Map<Long, ConversaVagasInteresseDTO> ultimaConversaVagasInteresse(Set<Long> aprendizIds) {
        Map<Long, ConversaVagasInteresseDTO> porAprendiz = new HashMap<>();
        List<Conversa> conversas = conversaRepository.buscarPorAssuntos(
                aprendizIds, ASSUNTOS_VAGAS_INTERESSE);
        for (Conversa conversa : conversas == null ? List.<Conversa>of() : conversas) {
            // A lista vem da mais recente para a mais antiga: fica a primeira de cada aprendiz.
            porAprendiz.putIfAbsent(conversa.getAprendiz().getId(),
                    new ConversaVagasInteresseDTO(conversa.getDataConversa(), conversa.getConteudo()));
        }
        return porAprendiz;
    }

    private AprendizProcessoDTO paraDTO(Aprendiz aprendiz, LocalDate hoje, List<Indicacao> indicacoes,
                                        Map<Long, Entrevista> entrevistaPorIndicacao,
                                        Map<Long, Oportunidade> oportunidades,
                                        List<CompetenciaContagemDTO> competencias,
                                        ConversaVagasInteresseDTO conversaVagasInteresse) {
        Turma turma = aprendiz.getTurma();

        SituacaoProcessoAprendiz situacao = SituacaoProcessoAprendiz.calcular(
                indicacoes.stream().map(Indicacao::getStatus).toList());

        List<HistoricoProcessoItemDTO> historico = indicacoes.stream()
                .map(indicacao -> paraHistorico(indicacao, entrevistaPorIndicacao.get(indicacao.getId()),
                        oportunidades.get(indicacao.getOportunidadeId())))
                .sorted(Comparator.comparing(HistoricoProcessoItemDTO::indicadaEm,
                        Comparator.nullsLast(Comparator.<OffsetDateTime>reverseOrder())))
                .toList();

        int entrevistasPendentes = (int) historico.stream()
                .filter(item -> item.entrevistaStatus() == StatusEntrevista.AGENDADA)
                .count();

        List<String> areas = aprendiz.getAreasInteresse() == null ? List.of()
                : aprendiz.getAreasInteresse().stream()
                .filter(area -> !Boolean.FALSE.equals(area.getAtivo()))
                .map(AreaInteresse::getNome)
                .filter(Objects::nonNull)
                .sorted(String::compareToIgnoreCase)
                .toList();

        return new AprendizProcessoDTO(
                aprendiz.getId(),
                aprendiz.getMatricula(),
                aprendiz.getNomeCompleto(),
                turma != null && turma.getCurso() != null ? turma.getCurso().getId() : null,
                turma != null && turma.getCurso() != null ? turma.getCurso().getNome() : null,
                turma != null ? turma.getCodigo() : null,
                aprendiz.getDataFimCurso(),
                ChronoUnit.DAYS.between(hoje, aprendiz.getDataFimCurso()),
                situacao,
                entrevistasPendentes,
                areas,
                competencias,
                historico,
                conversaVagasInteresse);
    }

    private static HistoricoProcessoItemDTO paraHistorico(Indicacao indicacao, Entrevista entrevista,
                                                          Oportunidade oportunidade) {
        return new HistoricoProcessoItemDTO(
                indicacao.getId(),
                indicacao.getOportunidadeId(),
                oportunidade != null ? oportunidade.getTitulo() : null,
                oportunidade != null ? oportunidade.getArea() : null,
                indicacao.getStatus(),
                indicacao.getCriadaEm(),
                entrevista != null ? entrevista.getId() : null,
                entrevista != null ? entrevista.getDataHora() : null,
                entrevista != null ? entrevista.getStatus() : null);
    }

    /** Uma entrevista por indicação (RF16-A1); se houver mais de uma, vale a de maior id. */
    private static Entrevista maisRecente(Entrevista a, Entrevista b) {
        if (a.getId() == null) return b;
        if (b.getId() == null) return a;
        return a.getId() >= b.getId() ? a : b;
    }
}
