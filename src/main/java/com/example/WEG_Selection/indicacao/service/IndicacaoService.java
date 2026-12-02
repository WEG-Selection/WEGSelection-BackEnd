package com.example.WEG_Selection.indicacao.service;

import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.alocacao.mapper.AlocacaoMapper;
import com.example.WEG_Selection.alocacao.model.Alocacao;
import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import com.example.WEG_Selection.alocacao.repository.AlocacaoRepository;
import com.example.WEG_Selection.aprendiz.dto.AprendizElegivelIndicacaoDTO;
import com.example.WEG_Selection.aprendiz.mapper.AprendizMapper;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.exception.ConflitoException;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.compartilhado.historico.service.HistoricoService;
import com.example.WEG_Selection.indicacao.dto.*;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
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
import java.util.Map;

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
    private final HistoricoService historicoService;

    /**
     * Indica um aprendiz para uma oportunidade.
     *
     * <p>Atende RF14-A1 a RF14-A6 (specs/005-indicacoes-entrevistas-alocacao). A unicidade da
     * indicação ativa também é garantida pelo índice único parcial do banco, que barra a
     * segunda gravação quando duas requisições simultâneas passam pela verificação (NC-04).</p>
     *
     * @param request oportunidade e aprendiz
     * @return a indicação criada
     * @throws RecursoNaoEncontradoException oportunidade ou aprendiz inexistente (404, RF14-A6)
     * @throws ConflitoException oportunidade indisponível ou indicação ativa repetida (409, RF14-A2/A3)
     * @throws ForaDoEscopoException aprendiz fora das turmas do coordenador (403, RF14-A5)
     * @throws RegraDeNegocioException aprendiz fora do período de indicação (422, RF14-A4)
     */
    @Transactional
    public IndicacaoResponseDTO criarIndicacao(IndicacaoRequestDTO request) {
        Usuario coordenador = obterUsuarioAutenticado();

        validarOportunidadeDisponivel(request.oportunidadeId());

        Aprendiz aprendiz = aprendizRepository.findById(request.aprendizId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aprendiz não encontrado com id: " + request.aprendizId()));

        validarElegibilidadeAprendiz(aprendiz, coordenador.getId());

        if (possuiIndicacaoAtiva(request.oportunidadeId(), request.aprendizId())) {
            throw new ConflitoException("O aprendiz " + aprendiz.getNomeCompleto() + " já foi indicado para esta oportunidade.");
        }

        Indicacao indicacao = Indicacao.builder()
                .oportunidadeId(request.oportunidadeId())
                .aprendiz(aprendiz)
                .coordenador(coordenador)
                .status(StatusIndicacao.INDICADA)
                .rankingScore(aprendiz.getMediaGlobal())
                .build();

        indicacao = indicacaoRepository.save(indicacao);
        registrarCriacaoHistorico(indicacao, coordenador);
        return toResponseDTO(indicacao);
    }

    /**
     * Indica vários aprendizes para a mesma oportunidade numa única transação: se um deles
     * falhar, nenhum é gravado. Aprendizes que já têm indicação ativa são ignorados.
     *
     * <p>Atende RF14-A1 a RF14-A6 (specs/005-indicacoes-entrevistas-alocacao).</p>
     *
     * @param request oportunidade e lista de aprendizes
     * @return as indicações criadas
     */
    @Transactional
    public List<IndicacaoResponseDTO> criarIndicacoesEmLote(IndicacaoBatchRequestDTO request) {
        Usuario coordenador = obterUsuarioAutenticado();
        validarOportunidadeDisponivel(request.oportunidadeId());
        List<IndicacaoResponseDTO> respostas = new ArrayList<>();

        for (Long aprendizId : request.aprendizesIds()) {
            Aprendiz aprendiz = aprendizRepository.findById(aprendizId)
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Aprendiz não encontrado com id: " + aprendizId));

            validarElegibilidadeAprendiz(aprendiz, coordenador.getId());

            if (!possuiIndicacaoAtiva(request.oportunidadeId(), aprendizId)) {
                Indicacao indicacao = Indicacao.builder()
                        .oportunidadeId(request.oportunidadeId())
                        .aprendiz(aprendiz)
                        .coordenador(coordenador)
                        .status(StatusIndicacao.INDICADA)
                        .rankingScore(aprendiz.getMediaGlobal())
                        .build();

                indicacao = indicacaoRepository.save(indicacao);
                registrarCriacaoHistorico(indicacao, coordenador);
                respostas.add(toResponseDTO(indicacao));
            }
        }

        return respostas;
    }

    @Transactional(readOnly = true)
    public List<IndicacaoResponseDTO> buscarPorOportunidade(Long oportunidadeId) {
        return indicacaoRepository.findByOportunidadeId(oportunidadeId).stream()
                .map(this::toResponseDTO)
                .toList();
    }

    /**
     * Cria a alocação de uma indicação aprovada.
     *
     * <p>Atende RF17-A1 (specs/005-indicacoes-entrevistas-alocacao): só indicação
     * {@code APROVADA} e uma alocação por indicação. A unicidade também é garantida pela
     * restrição única {@code uk_alocacao_indicacao}, que barra a segunda gravação quando duas
     * requisições simultâneas passam pela verificação (NC-05).</p>
     *
     * @param indicacaoId id da indicação
     * @param request     dados da alocação
     * @return a alocação criada
     * @throws RecursoNaoEncontradoException indicação ou responsável inexistente (404)
     * @throws RegraDeNegocioException indicação não aprovada ou que já tem alocação (422)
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
        historicoService.registrar("INDICACAO", indicacao.getId(), "ALOCACAO_CRIADA",
                obterUsuarioAutenticado(), null, indicacao.getStatus().name(),
                Map.of("areaDestino", alocacao.getAreaDestino(), "dataAlocacao", alocacao.getDataAlocacao().toString()));
        return alocacaoMapper.toResponse(alocacao);
    }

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

        long vagasAbertas = oportunidadeRepository.countVagasAbertas(StatusOportunidade.ABERTA);
        long vagasTotais = oportunidadeRepository.countVagasTotais();
        double pctPreenchido = vagasTotais > 0 ? ((double) vagasAbertas / vagasTotais) * 100.0 : 0.0;

        OportunidadesResumoDTO oportunidades = new OportunidadesResumoDTO(
                vagasAbertas,
                vagasTotais,
                Math.round(pctPreenchido * 10.0) / 10.0
        );

        return new DashboardResponseDTO(metricasGerais, situacaoAprendizes, comparativoTurmas, oportunidades);
    }

    private double calcularPercentual(long parte, long total) {
        if (total == 0) return 0.0;
        return Math.round(((double) parte / total) * 100.0 * 10.0) / 10.0;
    }

    /**
     * Confere se a oportunidade existe (RF14-A6) e está disponível para indicação (RF14-A2):
     * {@code ABERTA} e com o prazo de indicação ainda não vencido.
     */
    private void validarOportunidadeDisponivel(Long oportunidadeId) {
        Oportunidade oportunidade = oportunidadeRepository.findById(oportunidadeId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Oportunidade não encontrada com id: " + oportunidadeId));

        boolean aberta = oportunidade.getStatusOportunidade() == StatusOportunidade.ABERTA;
        boolean noPrazo = oportunidade.getPrazoIndicacao() == null
                || !oportunidade.getPrazoIndicacao().isBefore(LocalDate.now());
        if (!aberta || !noPrazo) {
            throw new ConflitoException("A oportunidade não está disponível para indicação.");
        }
    }

    /** Indicação ativa = qualquer status diferente de {@code RETIRADA} (RF14-A3). */
    private boolean possuiIndicacaoAtiva(Long oportunidadeId, Long aprendizId) {
        return indicacaoRepository.existsByOportunidadeIdAndAprendizIdAndStatusNot(
                oportunidadeId, aprendizId, StatusIndicacao.RETIRADA);
    }

    private void validarElegibilidadeAprendiz(Aprendiz aprendiz, Long coordenadorId) {

        if (aprendiz.getTurma() == null
                || aprendiz.getTurma().getCoordenador() == null
                || !aprendiz.getTurma().getCoordenador().getId().equals(coordenadorId)) {

            // Mensagem genérica do handler: não revela dados de aprendiz fora do escopo.
            throw new ForaDoEscopoException();
        }

        // RF14-A4: aprendiz inativo ou desligado não pode ser indicado (N-09). A lista de
        // elegíveis já filtrava por ATIVO; a indicação direta e em lote não conferiam.
        if (aprendiz.getStatus() != StatusAprendiz.ATIVO) {
            throw new RegraDeNegocioException(
                    "O aprendiz " + aprendiz.getNomeCompleto() + " não está ativo e não pode ser indicado.");
        }

        // Um aprendiz só pode ter uma vaga: aprovado em qualquer oportunidade não pode ser
        // indicado para outra. Vale para a indicação individual e para o lote.
        if (indicacaoRepository.existsByAprendizIdAndStatus(aprendiz.getId(), StatusIndicacao.APROVADA)) {
            throw new ConflitoException(
                    "O aprendiz " + aprendiz.getNomeCompleto() + " já foi aprovado em outra vaga e não pode ser indicado.");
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

    private Usuario resolverResponsavel(Long responsavelId) {
        if (responsavelId == null) {
            return null;
        }
        return usuarioRepository.findById(responsavelId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Responsável não encontrado com id: " + responsavelId));
    }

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

    private void registrarCriacaoHistorico(Indicacao indicacao, Usuario usuario) {
        Map<String, Object> dados = Map.of("indicacaoId", indicacao.getId());
        historicoService.registrar("INDICACAO", indicacao.getId(), "INDICACAO_CRIADA", usuario,
                null, indicacao.getStatus().name(), dados);
        historicoService.registrar("APRENDIZ", indicacao.getAprendiz().getId(), "INDICACAO_CRIADA", usuario,
                null, indicacao.getStatus().name(), dados);
        historicoService.registrar("OPORTUNIDADE", indicacao.getOportunidadeId(), "INDICACAO_CRIADA", usuario,
                null, indicacao.getStatus().name(), dados);
    }
}
