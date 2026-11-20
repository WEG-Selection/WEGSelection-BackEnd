package com.example.WEG_Selection.indicador.service;

import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import com.example.WEG_Selection.alocacao.repository.AlocacaoRepository;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.indicador.dto.IndicadoresOportunidadesDTO;
import com.example.WEG_Selection.indicador.dto.PainelTurmaDTO;
import com.example.WEG_Selection.indicador.dto.ResumoPainelDTO;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Indicadores do processo (specs/006-indicadores): painel por situação dos aprendizes e
 * andamento das oportunidades.
 *
 * <p><strong>Situação do aprendiz</strong> (spec 006, seção 3), uma e só uma por aprendiz,
 * o que garante {@code alocados + emProcesso + semOportunidade = total} (RF18-A3):</p>
 * <ol>
 *   <li>Alocado: tem alocação {@code ATIVA};</li>
 *   <li>Em processo: tem indicação {@code INDICADA}, {@code EM_ENTREVISTA} ou {@code APROVADA};</li>
 *   <li>Sem oportunidade: os demais.</li>
 * </ol>
 *
 * <p><strong>Escopo</strong> (RF18-A5): Gestão CTW e administrador veem todo o CTW; o
 * coordenador, só as turmas que coordena ou gere; nos indicadores de oportunidades, o autor
 * do processo vê só as que cadastrou.</p>
 */
@Service
@RequiredArgsConstructor
public class IndicadoresService {

    private static final Set<StatusIndicacao> EM_PROCESSO =
            Set.of(StatusIndicacao.INDICADA, StatusIndicacao.EM_ENTREVISTA, StatusIndicacao.APROVADA);

    private final TurmaRepository turmaRepository;
    private final AprendizRepository aprendizRepository;
    private final AlocacaoRepository alocacaoRepository;
    private final IndicacaoRepository indicacaoRepository;
    private final OportunidadeRepository oportunidadeRepository;
    private final EscopoService escopoService;

    /**
     * Resumo do painel, com filtros opcionais de turma e unidade (RF18-A1).
     *
     * @param turmaId   turma a considerar, ou {@code null} para todas do escopo
     * @param unidadeId unidade a considerar, ou {@code null}
     * @param usuario   usuário autenticado
     * @return totais e taxa de alocação
     * @throws RecursoNaoEncontradoException se a turma informada não existir (404)
     * @throws ForaDoEscopoException se a turma informada estiver fora do escopo (403)
     */
    @Transactional(readOnly = true)
    public ResumoPainelDTO resumo(Long turmaId, Long unidadeId, Usuario usuario) {
        List<Turma> turmas = turmasNoEscopo(usuario, unidadeId);
        if (turmaId != null) {
            Turma turma = turmaRepository.findById(turmaId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com id: " + turmaId));
            if (turmas.stream().noneMatch(t -> t.getId().equals(turma.getId()))) {
                throw new ForaDoEscopoException();
            }
            turmas = List.of(turma);
        }

        Map<Long, long[]> porTurma = contarPorTurma(turmas);
        long[] soma = new long[4];
        porTurma.values().forEach(c -> {
            for (int i = 0; i < soma.length; i++) {
                soma[i] += c[i];
            }
        });
        return new ResumoPainelDTO(soma[0], soma[1], soma[2], soma[3], percentual(soma[1], soma[0]));
    }

    /**
     * Situação por turma, inclusive turmas sem aprendizes (RF18-A2, RF18-A4).
     *
     * @param unidadeId unidade a considerar, ou {@code null}
     * @param usuario   usuário autenticado
     * @return uma linha por turma do escopo, em ordem de código
     */
    @Transactional(readOnly = true)
    public List<PainelTurmaDTO> turmas(Long unidadeId, Usuario usuario) {
        List<Turma> turmas = turmasNoEscopo(usuario, unidadeId);
        Map<Long, long[]> porTurma = contarPorTurma(turmas);
        return turmas.stream()
                .sorted(Comparator.comparing(Turma::getCodigo, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(t -> {
                    long[] c = porTurma.get(t.getId());
                    return new PainelTurmaDTO(t.getId(), t.getCodigo(), c[0], c[1], c[2], c[3]);
                })
                .toList();
    }

    /**
     * Vagas abertas x cadastradas e contagem por status (RF20-A1, RF20-A2).
     *
     * <p>{@code unidadeId} ainda não filtra: a oportunidade não tem unidade no modelo atual
     * <strong>[CONFIRMAR]</strong>.</p>
     *
     * @param unidadeId reservado para o filtro por unidade
     * @param usuario   usuário autenticado
     * @return indicadores de oportunidades
     */
    @Transactional(readOnly = true)
    public IndicadoresOportunidadesDTO oportunidades(Long unidadeId, Usuario usuario) {
        boolean soProprias = escopoService.veApenasOportunidadesProprias(usuario);
        List<Oportunidade> oportunidades = oportunidadeRepository.findAll().stream()
                .filter(o -> !soProprias || (o.getCriadoPor() != null
                        && Objects.equals(o.getCriadoPor().getId(), usuario.getId())))
                .toList();

        Map<StatusOportunidade, Long> porStatus = new EnumMap<>(StatusOportunidade.class);
        for (StatusOportunidade status : StatusOportunidade.values()) {
            porStatus.put(status, 0L);
        }
        long cadastradas = 0;
        long abertas = 0;
        LocalDate hoje = LocalDate.now();
        for (Oportunidade o : oportunidades) {
            long vagas = o.getQuantidadeVagas() == null ? 0 : Math.max(0, o.getQuantidadeVagas());
            cadastradas += vagas;
            if (o.getStatusOportunidade() != null) {
                porStatus.merge(o.getStatusOportunidade(), 1L, Long::sum);
            }
            boolean disponivel = o.getStatusOportunidade() == StatusOportunidade.ABERTA
                    && (o.getPrazoIndicacao() == null || !o.getPrazoIndicacao().isBefore(hoje));
            if (disponivel) {
                long aprovadas = indicacaoRepository.countByOportunidadeIdAndStatus(o.getId(), StatusIndicacao.APROVADA);
                abertas += Math.max(0, vagas - aprovadas);
            }
        }
        return new IndicadoresOportunidadesDTO(abertas, cadastradas, percentual(abertas, cadastradas), porStatus);
    }

    /** Turmas do escopo do usuário, opcionalmente só de uma unidade. */
    private List<Turma> turmasNoEscopo(Usuario usuario, Long unidadeId) {
        List<Turma> turmas = escopoService.leTodosOsAprendizes(usuario)
                ? turmaRepository.findAll()
                : turmaRepository.findAllById(escopoService.turmaIdsNoEscopo(usuario));
        return turmas.stream()
                .filter(t -> unidadeId == null
                        || (t.getUnidade() != null && unidadeId.equals(t.getUnidade().getId())))
                .toList();
    }

    /**
     * Conta, por turma, {@code [total, alocados, emProcesso, semOportunidade]}. Toda turma
     * informada aparece no mapa, mesmo sem aprendizes.
     */
    private Map<Long, long[]> contarPorTurma(List<Turma> turmas) {
        Map<Long, long[]> contagem = new HashMap<>();
        turmas.forEach(t -> contagem.put(t.getId(), new long[4]));
        if (turmas.isEmpty()) {
            return contagem;
        }

        Set<Long> alocados = alocacaoRepository.findAprendizIdsComAlocacao(StatusAlocacao.ATIVA);
        Set<Long> emProcesso = indicacaoRepository.findAprendizIdsComStatus(EM_PROCESSO);

        for (Object[] linha : aprendizRepository.findIdsETurmaPorTurmas(contagem.keySet())) {
            Long aprendizId = (Long) linha[0];
            long[] c = contagem.get((Long) linha[1]);
            c[0]++;
            if (alocados.contains(aprendizId)) {
                c[1]++;
            } else if (emProcesso.contains(aprendizId)) {
                c[2]++;
            } else {
                c[3]++;
            }
        }
        return contagem;
    }

    /** Percentual arredondado ao inteiro mais próximo; denominador zero → 0 (RF20-A2). */
    static int percentual(long parte, long total) {
        return total == 0 ? 0 : (int) Math.round(parte * 100.0 / total);
    }
}
