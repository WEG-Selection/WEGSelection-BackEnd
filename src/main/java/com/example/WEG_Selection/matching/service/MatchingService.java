package com.example.WEG_Selection.matching.service;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.NotaMateria;
import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.conversa.model.CompetenciaTag;
import com.example.WEG_Selection.conversa.model.Conversa;
import com.example.WEG_Selection.conversa.repository.CompetenciaTagRepository;
import com.example.WEG_Selection.conversa.repository.ConversaRepository;
import com.example.WEG_Selection.disciplina.model.Disciplina;
import com.example.WEG_Selection.matching.dto.CandidatoRanqueadoDTO;
import com.example.WEG_Selection.matching.dto.CandidatosResponseDTO;
import com.example.WEG_Selection.matching.dto.PerfilPesosDTO;
import com.example.WEG_Selection.matching.dto.RankingAprendizDTO;
import com.example.WEG_Selection.matching.dto.RankingTurmaItemDTO;
import com.example.WEG_Selection.matching.dto.RankingTurmaResponseDTO;
import com.example.WEG_Selection.matching.model.CandidatoMatching;
import com.example.WEG_Selection.matching.model.RequisitoMatching;
import com.example.WEG_Selection.matching.model.TextoNormalizado;
import com.example.WEG_Selection.matching.model.enums.PerfilPesos;
import com.example.WEG_Selection.matching.model.enums.ResultadoMatching;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.OportunidadeRequisito;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.TipoRequisito;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Collator;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Consultas do matching por critérios: candidatos de uma oportunidade (RF12) e
 * classificação técnica por turma e por aprendiz (RF13).
 *
 * <p>Todas as operações são somente leitura: consultar o ranking não cria indicação nem
 * altera a oportunidade (RF12-A11, constituição regra 1). O cálculo fica na
 * {@link CalculadoraMatching}; aqui só se buscam os dados, no escopo do usuário
 * (constituição regra 2).</p>
 *
 * <p>Atende RF12 e RF13 (specs/004-matching).</p>
 */
@Service
@RequiredArgsConstructor
public class MatchingService {

    private static final String CONVERSA_VISUALIZAR = "CONVERSA_VISUALIZAR";
    private static final int TAMANHO_TRECHO = 140;
    private static final int MAX_TRECHOS = 2;

    private final OportunidadeRepository oportunidadeRepository;
    private final AprendizRepository aprendizRepository;
    private final TurmaRepository turmaRepository;
    private final ConversaRepository conversaRepository;
    private final CompetenciaTagRepository competenciaTagRepository;
    private final EscopoService escopoService;
    private final CalculadoraMatching calculadora;

    /**
     * Lista os candidatos de uma oportunidade ordenados pelo score.
     *
     * @param oportunidadeId     oportunidade consultada
     * @param perfilSimulado     perfil para simular sem salvar; {@code null} usa o da vaga (RF12-A8)
     * @param frequenciaMinima   frequência mínima em %, opcional (RF12-A2)
     * @param page               página (começa em 0)
     * @param size               tamanho da página
     * @return ranking paginado e o contexto da consulta
     * @throws RecursoNaoEncontradoException oportunidade inexistente (404, RF12-A5)
     * @throws ForaDoEscopoException coordenador não atribuído à oportunidade (403, RF12-A5)
     */
    @Transactional(readOnly = true)
    public CandidatosResponseDTO listarCandidatos(Long oportunidadeId, PerfilPesos perfilSimulado,
                                                  BigDecimal frequenciaMinima, int page, int size) {
        Usuario usuario = usuarioAutenticado();
        Oportunidade oportunidade = oportunidadeRepository.findById(oportunidadeId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Oportunidade não encontrada com id: " + oportunidadeId));
        exigirOportunidadeNoEscopo(usuario, oportunidade);

        PerfilPesos perfilSalvo = PerfilPesos.deValorGravado(oportunidade.getPerfilPesos());
        PerfilPesos perfil = perfilSimulado != null ? perfilSimulado : perfilSalvo;
        boolean simulacao = perfilSimulado != null && perfilSimulado != perfilSalvo;

        if (!disponivel(oportunidade)) {
            return resposta(oportunidade, perfil, simulacao, ResultadoMatching.SOMENTE_VISUALIZACAO,
                    "Oportunidade indisponível: consulta só para visualização, sem ranking.",
                    List.of(), 0, page, size);
        }

        List<RequisitoMatching> requisitos = oportunidade.getRequisitos().stream()
                .map(this::paraRequisitoMatching)
                .toList();

        List<Long> turmaIds = escopoService.turmaIdsNoEscopo(usuario);
        List<Aprendiz> aprendizes = turmaIds.isEmpty() ? List.of()
                : aprendizRepository.findCandidatosParaMatching(turmaIds, oportunidadeId).stream()
                .filter(a -> frequenciaMinima == null
                        || (a.getFrequenciaPercentual() != null && a.getFrequenciaPercentual().compareTo(frequenciaMinima) >= 0))
                .toList();

        Map<Long, Map<Long, List<String>>> evidencias = buscarEvidencias(oportunidade, aprendizes);
        boolean podeVerTrechos = possuiPermissao(CONVERSA_VISUALIZAR);
        List<CandidatoMatching> candidatos = aprendizes.stream()
                .map(a -> paraCandidatoMatching(a, evidencias.getOrDefault(a.getId(), Map.of()), podeVerTrechos))
                .toList();

        CalculadoraMatching.Ranking ranking = calculadora.ranquear(candidatos, requisitos, perfil);
        if (ranking.candidatos().isEmpty()) {
            return resposta(oportunidade, perfil, simulacao, ResultadoMatching.NENHUMA_INDICACAO,
                    "Aguardando nova oportunidade", List.of(), ranking.eliminados(), page, size);
        }
        return resposta(oportunidade, perfil, simulacao, ResultadoMatching.RANQUEADO, null,
                ranking.candidatos(), ranking.eliminados(), page, size);
    }

    /**
     * Ranking técnico da turma: aprendizes {@code ATIVO} por média global decrescente,
     * desempate por nome A–Z, posições sequenciais, paginado.
     *
     * @param turmaId turma consultada
     * @param page    página (começa em 0)
     * @param size    tamanho da página
     * @return ranking paginado
     * @throws RecursoNaoEncontradoException turma inexistente (404)
     * @throws ForaDoEscopoException turma fora do escopo do usuário (403, RF13-A4)
     */
    @Transactional(readOnly = true)
    public RankingTurmaResponseDTO rankingDaTurma(Long turmaId, int page, int size) {
        Turma turma = turmaRepository.findById(turmaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com id: " + turmaId));
        escopoService.exigirTurmaNoEscopo(usuarioAutenticado(), turma);

        List<RankingTurmaItemDTO> itens = classificar(turma.getId());
        int tamanho = tamanhoValido(size);
        int inicio = Math.min(Math.max(page, 0) * tamanho, itens.size());
        int fim = Math.min(inicio + tamanho, itens.size());
        return new RankingTurmaResponseDTO(turma.getId(), turma.getCodigo(), itens.size(), Math.max(page, 0), tamanho,
                totalPaginas(itens.size(), tamanho), itens.subList(inicio, fim));
    }

    /**
     * Posição do aprendiz no ranking técnico da sua turma.
     *
     * @param aprendizId aprendiz consultado
     * @return posição e média
     * @throws RecursoNaoEncontradoException aprendiz inexistente (404)
     * @throws ForaDoEscopoException aprendiz fora do escopo do usuário (403, RF13-A4)
     */
    @Transactional(readOnly = true)
    public RankingAprendizDTO rankingDoAprendiz(Long aprendizId) {
        Aprendiz aprendiz = escopoService.exigirAprendizNoEscopo(usuarioAutenticado(), aprendizId);
        Turma turma = aprendiz.getTurma();
        if (turma == null) {
            return new RankingAprendizDTO(aprendiz.getId(), aprendiz.getNomeCompleto(), null, null, null, 0,
                    aprendiz.getMediaGlobal());
        }
        List<RankingTurmaItemDTO> itens = classificar(turma.getId());
        Integer posicao = itens.stream()
                .filter(item -> item.aprendizId().equals(aprendiz.getId()))
                .map(RankingTurmaItemDTO::posicao)
                .findFirst()
                .orElse(null);
        return new RankingAprendizDTO(aprendiz.getId(), aprendiz.getNomeCompleto(), turma.getId(), turma.getCodigo(),
                posicao, itens.size(), aprendiz.getMediaGlobal());
    }

    /**
     * Lista os perfis de pesos prontos (seção 3 da spec 004).
     *
     * @return os perfis disponíveis
     */
    public List<PerfilPesosDTO> listarPerfis() {
        return Arrays.stream(PerfilPesos.values()).map(PerfilPesosDTO::de).toList();
    }

    // ------------------------------------------------------------------ apoio

    /** RF13-A1: média decrescente (sem média por último), nome A–Z, posição sequencial. */
    private List<RankingTurmaItemDTO> classificar(Long turmaId) {
        Collator collator = Collator.getInstance(Locale.of("pt", "BR"));
        collator.setStrength(Collator.PRIMARY);
        List<Aprendiz> ativos = aprendizRepository.findByTurmaId(turmaId).stream()
                .filter(a -> a.getStatus() == StatusAprendiz.ATIVO)
                .sorted(Comparator.comparing(Aprendiz::getMediaGlobal, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(a -> a.getNomeCompleto() == null ? "" : a.getNomeCompleto(), collator)
                        .thenComparing(Aprendiz::getId))
                .toList();
        List<RankingTurmaItemDTO> itens = new ArrayList<>();
        for (int i = 0; i < ativos.size(); i++) {
            Aprendiz a = ativos.get(i);
            itens.add(new RankingTurmaItemDTO(i + 1, a.getId(), a.getNomeCompleto(), a.getMatricula(), a.getMediaGlobal()));
        }
        return itens;
    }

    /**
     * RF12-A5: o administrador vê qualquer oportunidade; o coordenador, só as que lhe foram
     * atribuídas. Oportunidade ainda sem coordenador atribuído fica visível [CONFIRMAR].
     */
    private void exigirOportunidadeNoEscopo(Usuario usuario, Oportunidade oportunidade) {
        if (escopoService.acessoTotal(usuario) || oportunidade.getCoordenadores().isEmpty()) {
            return;
        }
        boolean atribuido = oportunidade.getCoordenadores().stream()
                .anyMatch(coordenador -> Objects.equals(coordenador.getId(), usuario.getId()));
        if (!atribuido) {
            throw new ForaDoEscopoException();
        }
    }

    /** Disponível = {@code ABERTA} e dentro do prazo de indicação (spec 003, seção 4). */
    private boolean disponivel(Oportunidade oportunidade) {
        return oportunidade.getStatusOportunidade() == StatusOportunidade.ABERTA
                && (oportunidade.getPrazoIndicacao() == null
                || !oportunidade.getPrazoIndicacao().isBefore(LocalDate.now()));
    }

    private RequisitoMatching paraRequisitoMatching(OportunidadeRequisito requisito) {
        TipoRequisito tipo = TipoRequisito.COMPORTAMENTAL.name().equalsIgnoreCase(requisito.getTipo())
                ? TipoRequisito.COMPORTAMENTAL : TipoRequisito.TECNICO;
        List<String> disciplinas = requisito.getDisciplinas().stream()
                .map(Disciplina::getNome)
                .filter(Objects::nonNull)
                .sorted()
                .toList();
        return new RequisitoMatching(requisito.getId(), requisito.getDescricao(), tipo,
                Boolean.TRUE.equals(requisito.getObrigatorio()), requisito.getNotaMinima(), disciplinas);
    }

    /**
     * Notas por disciplina: a nota é gravada por matéria, e a matéria é ligada à disciplina
     * do requisito pelo nome (sem acento e sem diferença de maiúsculas).
     */
    private CandidatoMatching paraCandidatoMatching(Aprendiz aprendiz, Map<Long, List<String>> evidencias,
                                                    boolean podeVerTrechos) {
        Map<String, BigDecimal> notas = new HashMap<>();
        for (NotaMateria nota : aprendiz.getNotas()) {
            if (nota.getMateria() != null && nota.getNota() != null) {
                notas.put(TextoNormalizado.de(nota.getMateria().getNomeExibicao()), nota.getNota());
                notas.putIfAbsent(TextoNormalizado.de(nota.getMateria().name()), nota.getNota());
            }
        }
        Map<Long, Integer> contagem = new HashMap<>();
        Map<Long, List<String>> trechos = new HashMap<>();
        evidencias.forEach((requisitoId, textos) -> {
            contagem.put(requisitoId, textos.size());
            if (podeVerTrechos) {
                trechos.put(requisitoId, textos.stream().limit(MAX_TRECHOS).map(MatchingService::trecho).toList());
            }
        });
        String turma = aprendiz.getTurma() == null ? null : aprendiz.getTurma().getCodigo();
        return new CandidatoMatching(aprendiz.getId(), aprendiz.getNomeCompleto(), aprendiz.getMatricula(), turma,
                aprendiz.getMediaGlobal(), notas, contagem, trechos);
    }

    /**
     * Evidências dos requisitos comportamentais: conversas do aprendiz marcadas com a
     * competência ou que citam o nome ou um sinônimo dela. Só consulta as conversas quando
     * a vaga tem requisito comportamental.
     *
     * @return por aprendiz, por requisito, o texto das conversas com evidência
     */
    private Map<Long, Map<Long, List<String>>> buscarEvidencias(Oportunidade oportunidade, List<Aprendiz> aprendizes) {
        List<OportunidadeRequisito> comportamentais = oportunidade.getRequisitos().stream()
                .filter(r -> TipoRequisito.COMPORTAMENTAL.name().equalsIgnoreCase(r.getTipo()))
                .toList();
        if (comportamentais.isEmpty() || aprendizes.isEmpty()) {
            return Map.of();
        }

        List<Long> competenciaIds = comportamentais.stream()
                .map(OportunidadeRequisito::getCompetenciaId).filter(Objects::nonNull).distinct().toList();
        Map<Long, CompetenciaTag> competencias = new HashMap<>();
        competenciaTagRepository.findAllById(competenciaIds).forEach(c -> competencias.put(c.getId(), c));

        List<Conversa> conversas = conversaRepository.findByAprendizIdIn(aprendizes.stream().map(Aprendiz::getId).toList());
        Map<Long, Map<Long, List<String>>> resultado = new HashMap<>();
        for (Conversa conversa : conversas) {
            Long aprendizId = conversa.getAprendiz().getId();
            for (OportunidadeRequisito requisito : comportamentais) {
                if (evidencia(conversa, requisito, competencias.get(requisito.getCompetenciaId()))) {
                    resultado.computeIfAbsent(aprendizId, id -> new HashMap<>())
                            .computeIfAbsent(requisito.getId(), id -> new ArrayList<>())
                            .add(conversa.getConteudo());
                }
            }
        }
        return resultado;
    }

    private static boolean evidencia(Conversa conversa, OportunidadeRequisito requisito, CompetenciaTag competencia) {
        if (competencia == null) {
            return TextoNormalizado.contem(conversa.getConteudo(), requisito.getDescricao());
        }
        boolean marcada = conversa.getCompetencias() != null && conversa.getCompetencias().stream()
                .anyMatch(tag -> Objects.equals(tag.getId(), competencia.getId()));
        if (marcada) {
            return true;
        }
        Stream<String> termos = Stream.concat(Stream.of(competencia.getNome()),
                competencia.getSinonimos() == null ? Stream.empty() : Arrays.stream(competencia.getSinonimos()));
        return termos.anyMatch(termo -> TextoNormalizado.contem(conversa.getConteudo(), termo));
    }

    private static String trecho(String texto) {
        if (texto == null) {
            return "";
        }
        String limpo = texto.strip().replaceAll("\\s+", " ");
        return limpo.length() <= TAMANHO_TRECHO ? limpo : limpo.substring(0, TAMANHO_TRECHO) + "…";
    }

    private CandidatosResponseDTO resposta(Oportunidade oportunidade, PerfilPesos perfil, boolean simulacao,
                                           ResultadoMatching resultado, String mensagem,
                                           List<CandidatoRanqueadoDTO> candidatos, int eliminados, int page, int size) {
        int tamanho = tamanhoValido(size);
        int pagina = Math.max(page, 0);
        int inicio = Math.min(pagina * tamanho, candidatos.size());
        int fim = Math.min(inicio + tamanho, candidatos.size());
        return new CandidatosResponseDTO(oportunidade.getId(), oportunidade.getTitulo(), perfil, simulacao,
                resultado, mensagem, candidatos.size(), eliminados, pagina, tamanho,
                totalPaginas(candidatos.size(), tamanho), candidatos.subList(inicio, fim));
    }

    private static int tamanhoValido(int size) {
        return size <= 0 ? 20 : Math.min(size, 100);
    }

    private static int totalPaginas(int total, int tamanho) {
        return total == 0 ? 0 : (total + tamanho - 1) / tamanho;
    }

    private static boolean possuiPermissao(String permissao) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> permissao.equals(a.getAuthority()));
    }

    private static Usuario usuarioAutenticado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Usuario usuario) {
            return usuario;
        }
        throw new ForaDoEscopoException();
    }
}
