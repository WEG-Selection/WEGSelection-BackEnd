package com.example.WEG_Selection.compartilhado.historico.service;

import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.historico.dto.HistoricoResponse;
import com.example.WEG_Selection.compartilhado.historico.model.Historico;
import com.example.WEG_Selection.compartilhado.historico.repository.HistoricoRepository;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
