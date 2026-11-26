package com.example.WEG_Selection.compartilhado.historico.service;

import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.compartilhado.historico.dto.HistoricoResponse;
import com.example.WEG_Selection.compartilhado.historico.dto.HistoricoCoordenacaoItem;
import com.example.WEG_Selection.compartilhado.historico.model.Historico;
import com.example.WEG_Selection.compartilhado.historico.repository.HistoricoRepository;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Registra eventos e consulta o histórico respeitando o escopo da entidade consultada.
 * Atende RF21-A1, RF21-A2, RF21-A4 e RF21-A5 (specs/007-historico-e-carga-de-dados).
 */
@Service
@RequiredArgsConstructor
public class HistoricoService {
    private final HistoricoRepository historicoRepository;
    private final AprendizRepository aprendizRepository;
    private final IndicacaoRepository indicacaoRepository;
    private final OportunidadeRepository oportunidadeRepository;
    private final EscopoService escopoService;
    private final ObjectMapper objectMapper;
    private final EntrevistaRepository entrevistaRepository;

    /** Grava um evento na transação corrente da mudança de negócio.
     * @param tipo tipo da entidade; @param entidadeId id da entidade; @param evento código do evento
     * @param usuario usuário responsável; @param anterior status anterior; @param novo status novo
     * @param dados propriedades adicionais não sensíveis
     */
    @Transactional
    public void registrar(String tipo, Long entidadeId, String evento, Usuario usuario,
                          String anterior, String novo, Map<String, Object> dados) {
        historicoRepository.inserir(tipo, entidadeId, evento,
                usuario == null ? null : usuario.getId(), anterior, novo,
                objectMapper.writeValueAsString(dados == null ? Map.of() : dados));
    }

    /** Consulta eventos recentes do aprendiz após validar sua existência e escopo.
     * @param id identificador do aprendiz; @param usuario usuário autenticado
     * @return eventos mais recentes primeiro
     */
    @Transactional(readOnly = true)
    public List<HistoricoResponse> doAprendiz(Long id, Usuario usuario) {
        escopoService.exigirAprendizNoEscopo(usuario, id);
        return listar("APRENDIZ", id);
    }

    /** Consulta eventos recentes da oportunidade após validar acesso de escopo.
     * @param id identificador da oportunidade; @param usuario usuário autenticado
     * @return eventos mais recentes primeiro
     */
    @Transactional(readOnly = true)
    public List<HistoricoResponse> daOportunidade(Long id, Usuario usuario) {
        var oportunidade = oportunidadeRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Oportunidade não encontrada."));
        if (!escopoService.acessoTotal(usuario) && oportunidade.getCoordenadores().stream()
                .noneMatch(coordenador -> coordenador.getId().equals(usuario.getId()))) {
            Set<Long> indicacoesNoEscopo = indicacaoRepository
                    .findByOportunidadeIdAndGestorDaTurma(id, usuario.getId()).stream()
                    .map(indicacao -> indicacao.getId()).collect(Collectors.toSet());
            if (indicacoesNoEscopo.isEmpty()) {
                throw new ForaDoEscopoException();
            }
            return historicoRepository.findByEntidadeTipoAndEntidadeIdOrderByCriadoEmDescIdDesc("OPORTUNIDADE", id)
                    .stream()
                    .filter(evento -> pertenceAIndicacoes(evento, indicacoesNoEscopo))
                    .map(this::paraResponse)
                    .toList();
        }
        return listar("OPORTUNIDADE", id);
    }

    /** Consulta eventos recentes da indicação validando o escopo do aprendiz associado.
     * @param id identificador da indicação; @param usuario usuário autenticado
     * @return eventos mais recentes primeiro
     */
    @Transactional(readOnly = true)
    public List<HistoricoResponse> daIndicacao(Long id, Usuario usuario) {
        var indicacao = indicacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Indicação não encontrada."));
        escopoService.exigirAprendizNoEscopo(usuario, indicacao.getAprendiz().getId());
        return listar("INDICACAO", id);
    }

    /**
     * Consulta o histórico funcional da coordenação por categoria, limitando a busca às
     * turmas do usuário antes de carregar indicações ou entrevistas.
     * @param categoria {@code APROVADOS} ou {@code ENTREVISTAS}
     * @param turmaId filtro opcional por turma
     * @param usuario usuário autenticado
     * @return itens da categoria solicitada, em ordem cronológica decrescente
     * @throws ForaDoEscopoException quando a turma solicitada não pertence ao usuário
     * @throws RegraDeNegocioException quando a categoria não é reconhecida
     * <p>Atende RF21-A11 (specs/007-historico-e-carga-de-dados).</p>
     */
    @Transactional(readOnly = true)
    public List<HistoricoCoordenacaoItem> daCoordenacao(String categoria, Long turmaId, Usuario usuario) {
        List<Long> turmaIds = escopoService.turmaIdsNoEscopo(usuario);
        if (turmaId != null && !turmaIds.contains(turmaId)) {
            throw new ForaDoEscopoException();
        }
        if (turmaIds.isEmpty()) {
            return List.of();
        }

        String tipo = categoria == null ? "" : categoria.trim().toUpperCase();
        if ("APROVADOS".equals(tipo)) {
            return indicacaoRepository.buscarAprovadasNoEscopo(turmaIds, turmaId,
                            Sort.by(Sort.Direction.DESC, "criadaEm").and(Sort.by(Sort.Direction.DESC, "id")))
                    .stream()
                    .map(indicacao -> {
                        var aprendiz = indicacao.getAprendiz();
                        var vaga = oportunidadeRepository.findById(indicacao.getOportunidadeId()).orElse(null);
                        return new HistoricoCoordenacaoItem("APROVADO", aprendiz.getTurma().getId(),
                                aprendiz.getTurma().getCodigo(), aprendiz.getId(), aprendiz.getNomeCompleto(),
                                indicacao.getOportunidadeId(), vaga == null ? null : vaga.getTitulo(), null,
                                indicacao.getAtualizadoEm(), "APROVADA", null);
                    }).toList();
        }
        if ("ENTREVISTAS".equals(tipo)) {
            return entrevistaRepository.buscarHistoricoCoordenacao(turmaIds, turmaId).stream()
                    .map(entrevista -> {
                        var indicacao = entrevista.getIndicacao();
                        var aprendiz = indicacao.getAprendiz();
                        var resultado = entrevista.getResultado();
                        return new HistoricoCoordenacaoItem("ENTREVISTA", aprendiz.getTurma().getId(),
                                aprendiz.getTurma().getCodigo(), aprendiz.getId(), aprendiz.getNomeCompleto(),
                                indicacao.getOportunidadeId(), oportunidadeRepository.findById(indicacao.getOportunidadeId())
                                        .map(vaga -> vaga.getTitulo()).orElse(null), entrevista.getId(),
                                resultado != null && resultado.getRegistradoEm() != null
                                        ? resultado.getRegistradoEm() : entrevista.getDataHora(),
                                resultado == null ? null : resultado.getResultado(),
                                entrevista.getGestor());
                    }).toList();
        }
        throw new RegraDeNegocioException("Categoria inválida. Use APROVADOS ou ENTREVISTAS.");
    }

    private List<HistoricoResponse> listar(String tipo, Long id) {
        return historicoRepository.findByEntidadeTipoAndEntidadeIdOrderByCriadoEmDescIdDesc(tipo, id)
                .stream().map(this::paraResponse).toList();
    }

    private boolean pertenceAIndicacoes(Historico evento, Set<Long> indicacoesNoEscopo) {
        Object indicacaoId = evento.getDados() == null ? null : evento.getDados().get("indicacaoId");
        if (indicacaoId instanceof Number numero) {
            return indicacoesNoEscopo.contains(numero.longValue());
        }
        return indicacaoId != null && indicacoesNoEscopo.contains(Long.valueOf(indicacaoId.toString()));
    }

    private HistoricoResponse paraResponse(Historico historico) {
        return new HistoricoResponse(historico.getId(), historico.getEntidadeTipo(), historico.getEntidadeId(),
                historico.getEvento(), historico.getUsuario() == null ? null : historico.getUsuario().getId(),
                historico.getCriadoEm(), historico.getStatusAnterior(), historico.getStatusNovo(), historico.getDados());
    }
}
