package com.example.WEG_Selection.indicacao.service;

import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.alocacao.mapper.AlocacaoMapper;
import com.example.WEG_Selection.alocacao.model.Alocacao;
import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import com.example.WEG_Selection.alocacao.repository.AlocacaoRepository;
import com.example.WEG_Selection.aprendiz.dto.AprendizElegivelIndicacaoDTO;
import com.example.WEG_Selection.aprendiz.mapper.AprendizMapper;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.indicacao.dto.*;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Regras de indicação de aprendizes, alocação e consolidação dos indicadores do dashboard.
 * A indicação exige elegibilidade do aprendiz (turma do coordenador e conclusão do curso
 * entre hoje e os próximos 120 dias).
 *
 * <p>Atende RF14, RF15, RF17-A1 (specs/005-indicacoes-entrevistas-alocacao) e RF18/RF20
 * (specs/006-indicadores).</p>
 */
@Service
@RequiredArgsConstructor
public class IndicacaoService {

    private final IndicacaoRepository indicacaoRepository;
    private final AlocacaoRepository alocacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AprendizRepository aprendizRepository;
    private final OportunidadeRepository oportunidadeRepository;
    private final AlocacaoMapper alocacaoMapper;
    private final AprendizMapper aprendizMapper;

    /**
     * Cria uma indicação individual, validando a elegibilidade e a duplicidade.
     *
     * @param request oportunidade e aprendiz
     * @return indicação criada
     * @throws RecursoNaoEncontradoException se o aprendiz não existir
     * @throws RegraDeNegocioException       se o aprendiz não for elegível ou já estiver indicado
     */
    @Transactional
    public IndicacaoResponseDTO criarIndicacao(IndicacaoRequestDTO request) {
        Usuario coordenador = obterUsuarioAutenticado();

        Aprendiz aprendiz = aprendizRepository.findById(request.aprendizId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aprendiz não encontrado com id: " + request.aprendizId()));

        validarElegibilidadeAprendiz(aprendiz, coordenador.getId());

        if (indicacaoRepository.existsByOportunidadeIdAndAprendizId(request.oportunidadeId(), request.aprendizId())) {
            throw new RegraDeNegocioException("O aprendiz " + aprendiz.getNomeCompleto() + " já foi indicado para esta oportunidade.");
        }

        Indicacao indicacao = Indicacao.builder()
                .oportunidadeId(request.oportunidadeId())
                .aprendiz(aprendiz)
                .coordenador(coordenador)
                .status(StatusIndicacao.INDICADA)
                .rankingScore(aprendiz.getMediaGlobal())
                .build();

        indicacao = indicacaoRepository.save(indicacao);
        return toResponseDTO(indicacao);
    }

    /**
     * Cria indicações em lote para a mesma oportunidade, ignorando aprendizes já indicados.
     *
     * @param request oportunidade e lista de aprendizes
     * @return indicações criadas
     * @throws RecursoNaoEncontradoException se algum aprendiz não existir
     * @throws RegraDeNegocioException       se algum aprendiz não for elegível
     */
    @Transactional
    public List<IndicacaoResponseDTO> criarIndicacoesEmLote(IndicacaoBatchRequestDTO request) {
        Usuario coordenador = obterUsuarioAutenticado();
        List<IndicacaoResponseDTO> respostas = new ArrayList<>();

        for (Long aprendizId : request.aprendizesIds()) {
            Aprendiz aprendiz = aprendizRepository.findById(aprendizId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Aprendiz não encontrado com id: " + aprendizId));

            validarElegibilidadeAprendiz(aprendiz, coordenador.getId());

            if (!indicacaoRepository.existsByOportunidadeIdAndAprendizId(request.oportunidadeId(), aprendizId)) {
                Indicacao indicacao = Indicacao.builder()
                        .oportunidadeId(request.oportunidadeId())
                        .aprendiz(aprendiz)
                        .coordenador(coordenador)
                        .status(StatusIndicacao.INDICADA)
                        .rankingScore(aprendiz.getMediaGlobal())
                        .build();

                indicacao = indicacaoRepository.save(indicacao);
                respostas.add(toResponseDTO(indicacao));
            }
        }

        return respostas;
    }

    /**
     * Lista as indicações de uma oportunidade.
     *
     * @param oportunidadeId identificador da oportunidade
     * @return indicações da oportunidade
     */
    @Transactional(readOnly = true)
    public List<IndicacaoResponseDTO> buscarPorOportunidade(Long oportunidadeId) {
        return indicacaoRepository.findByOportunidadeId(oportunidadeId).stream()
                .map(this::toResponseDTO)
                .toList();
    }

    /**
     * Aloca o aprendiz de uma indicação aprovada, criando uma única alocação ativa.
     *
     * @param indicacaoId identificador da indicação
     * @param request     dados da alocação
     * @return alocação criada
     * @throws RecursoNaoEncontradoException se a indicação ou o responsável não existirem
     * @throws RegraDeNegocioException       se a indicação não estiver aprovada ou já tiver alocação
     */
    @Transactional
    public AlocacaoResponseDTO alocar(Long indicacaoId, CriarAlocacaoRequestDTO request) {
        Indicacao indicacao = indicacaoRepository.findById(indicacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Indicação não encontrada com id: " + indicacaoId));

        if (indicacao.getStatus() != StatusIndicacao.APROVADA) {
            throw new RegraDeNegocioException("Só é possível alocar aprendiz de indicação APROVADA.");
        }

        if (alocacaoRepository.existsByIndicacaoId(indicacaoId)) {
            throw new RegraDeNegocioException("Esta indicação já possui uma alocação.");
        }

        Alocacao alocacao = Alocacao.builder()
                .indicacao(indicacao)
                .areaDestino(request.areaDestino())
                .dataAlocacao(request.dataAlocacao())
                .responsavel(resolverResponsavel(request.responsavelId()))
                .status(StatusAlocacao.ATIVA)
                .build();

        alocacao = alocacaoRepository.save(alocacao);
        return alocacaoMapper.toResponse(alocacao);
    }

    /**
     * Consolida os dados do dashboard: métricas gerais, distribuição por situação,
     * comparativo por turma e resumo de vagas.
     *
     * @param turmaId filtro por turma (opcional)
     * @param unidade filtro por unidade (opcional)
     * @return dados consolidados do dashboard
     */
    @Transactional(readOnly = true)
    public DashboardResponseDTO obterDadosDashboard(Long turmaId, String unidade) {
        long totalAprendizes = aprendizRepository.countByFiltros(turmaId, unidade);
        long alocados = aprendizRepository.countAlocadosByFiltros(turmaId, unidade);
        long emProcesso = aprendizRepository.countEmProcessoByFiltros(turmaId, unidade);
        long semOportunidade = aprendizRepository.countSemOportunidadeByFiltros(turmaId, unidade);

        double taxaAlocacao = totalAprendizes > 0 ? ((double) alocados / totalAprendizes) * 100.0 : 0.0;
        taxaAlocacao = Math.round(taxaAlocacao * 10.0) / 10.0;

        MetricasGeraisDTO metricasGerais = new MetricasGeraisDTO(
                totalAprendizes,
                taxaAlocacao,
                alocados,
                emProcesso,
                semOportunidade
        );

        List<SituacaoAprendizDTO> situacaoAprendizes = List.of(
                new SituacaoAprendizDTO("Alocados", alocados, calcularPercentual(alocados, totalAprendizes)),
                new SituacaoAprendizDTO("Em Processo", emProcesso, calcularPercentual(emProcesso, totalAprendizes)),
                new SituacaoAprendizDTO("Sem Oportunidade", semOportunidade, calcularPercentual(semOportunidade, totalAprendizes))
        );

        List<ComparativoTurmaDTO> comparativoTurmas = aprendizRepository.findComparativoPorTurma(unidade);

        long vagasAbertas = oportunidadeRepository.countVagasAbertas();
        long vagasTotais = oportunidadeRepository.countVagasTotais();
        double pctPreenchido = vagasTotais > 0 ? ((double) vagasAbertas / vagasTotais) * 100.0 : 0.0;

        OportunidadesResumoDTO oportunidades = new OportunidadesResumoDTO(
                vagasAbertas,
                vagasTotais,
                Math.round(pctPreenchido * 10.0) / 10.0
        );

        return new DashboardResponseDTO(metricasGerais, situacaoAprendizes, comparativoTurmas, oportunidades);
    }

    /**
     * Calcula o percentual de uma parte sobre o total, arredondado a uma casa decimal.
     *
     * @param parte quantidade parcial
     * @param total quantidade total
     * @return percentual, ou {@code 0.0} quando o total é zero
     */
    private double calcularPercentual(long parte, long total) {
        if (total == 0) return 0.0;
        return Math.round(((double) parte / total) * 100.0 * 10.0) / 10.0;
    }

    /**
     * Valida se o aprendiz pertence a uma turma coordenada pelo usuário e se a conclusão do
     * curso ocorre entre hoje e os próximos 120 dias.
     *
     * @param aprendiz      aprendiz a validar
     * @param coordenadorId identificador do coordenador autenticado
     * @throws RegraDeNegocioException se o aprendiz não for elegível
     */
    private void validarElegibilidadeAprendiz(Aprendiz aprendiz, Long coordenadorId) {

        if (aprendiz.getTurma() == null
                || aprendiz.getTurma().getCoordenador() == null
                || !aprendiz.getTurma().getCoordenador().getId().equals(coordenadorId)) {

            throw new RegraDeNegocioException(
                    "O aprendiz " + aprendiz.getNomeCompleto()
                            + " não pertence a uma turma coordenada por você."
            );
        }

        LocalDate hoje = LocalDate.now();
        LocalDate dataLimite = hoje.plusDays(120);

        if (aprendiz.getDataFimCurso() == null
                || aprendiz.getDataFimCurso().isBefore(hoje)
                || aprendiz.getDataFimCurso().isAfter(dataLimite)) {

            throw new RegraDeNegocioException(
                    "O aprendiz " + aprendiz.getNomeCompleto()
                            + " não está dentro do período permitido para indicação. "
                            + "A conclusão do curso deve ocorrer entre hoje e os próximos 120 dias."
            );
        }
    }

    /**
     * Obtém o usuário autenticado a partir do contexto de segurança.
     *
     * @return usuário autenticado
     * @throws RegraDeNegocioException       se não houver autenticação válida
     * @throws RecursoNaoEncontradoException se o usuário não existir mais no banco
     */
    private Usuario obterUsuarioAutenticado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated()) {
            throw new RegraDeNegocioException("Usuário não autenticado.");
        }

        Object principal = auth.getPrincipal();

        if (principal instanceof Usuario usuario) {
            return usuarioRepository.findById(usuario.getId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Coordenador não encontrado com id: " + usuario.getId()));
        }

        throw new RegraDeNegocioException("Principal de autenticação inválido.");
    }

    /**
     * Resolve o responsável pela alocação quando informado.
     *
     * @param responsavelId identificador do responsável (opcional)
     * @return usuário responsável ou {@code null}
     * @throws RecursoNaoEncontradoException se o responsável não existir
     */
    private Usuario resolverResponsavel(Long responsavelId) {
        if (responsavelId == null) {
            return null;
        }
        return usuarioRepository.findById(responsavelId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Responsável não encontrado com id: " + responsavelId));
    }

    /**
     * Converte a entidade de indicação no DTO de saída.
     *
     * @param indicacao indicação a converter
     * @return DTO com os dados da indicação e do aprendiz
     */
    private IndicacaoResponseDTO toResponseDTO(Indicacao indicacao) {
        return new IndicacaoResponseDTO(
                indicacao.getId(),
                indicacao.getOportunidadeId(),
                indicacao.getAprendiz().getId(),
                indicacao.getAprendiz().getNomeCompleto(),
                indicacao.getAprendiz().getMatricula(),
                indicacao.getStatus()
        );
    }

    /**
     * Lista os aprendizes elegíveis para indicação pelo coordenador autenticado.
     *
     * @return aprendizes das turmas do coordenador com conclusão entre hoje e 120 dias
     */
    @Transactional(readOnly = true)
    public List<AprendizElegivelIndicacaoDTO> listarAprendizesElegiveisParaIndicacao() {
        Usuario coordenador = obterUsuarioAutenticado();

        LocalDate hoje = LocalDate.now();
        LocalDate dataLimite = hoje.plusDays(120);

        return aprendizRepository.findElegiveisParaIndicacao(
                        coordenador.getId(),
                        hoje,
                        dataLimite
                ).stream()
                .map(aprendizMapper::toElegivelIndicacao)
                .toList();
    }
}
