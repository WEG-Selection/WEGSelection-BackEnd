package com.example.WEG_Selection.indicacao.service;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ConflitoException;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.compartilhado.historico.service.HistoricoService;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.indicacao.dto.IndicacaoResponseDTO;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.*;

/**
 * Acompanhamento das indicações (RF15 e RF14-A7, specs/005-indicacoes-entrevistas-alocacao):
 * listagem com filtros e escopo, mudança de status pela máquina de estados e cancelamento.
 *
 * <p>Máquina de estados: {@code INDICADA → EM_ENTREVISTA → APROVADA | REPROVADA} e
 * {@code INDICADA | EM_ENTREVISTA → RETIRADA}. {@code APROVADA}, {@code REPROVADA} e
 * {@code RETIRADA} são finais. Toda mudança grava auditoria (RF15-A3).</p>
 */
@Service
@RequiredArgsConstructor
public class IndicacaoAcompanhamentoService {

    private static final Map<StatusIndicacao, Set<StatusIndicacao>> TRANSICOES = Map.of(
            INDICADA, EnumSet.of(EM_ENTREVISTA, RETIRADA),
            EM_ENTREVISTA, EnumSet.of(APROVADA, REPROVADA, RETIRADA),
            APROVADA, EnumSet.noneOf(StatusIndicacao.class),
            REPROVADA, EnumSet.noneOf(StatusIndicacao.class),
            RETIRADA, EnumSet.noneOf(StatusIndicacao.class));

    private final IndicacaoRepository indicacaoRepository;
    private final EntrevistaRepository entrevistaRepository;
    private final OportunidadeRepository oportunidadeRepository;
    private final EscopoService escopoService;
    private final HistoricoService historicoService;

    /**
     * Lista as indicações com os filtros informados, só com aprendizes no escopo do usuário
     * (RF15-A1). Coordenador sem curso no escopo recebe página vazia.
     *
     * @param oportunidadeId filtro opcional por oportunidade
     * @param aprendizId     filtro opcional por aprendiz
     * @param status         filtro opcional por status
     * @param pageable       paginação e ordenação
     * @param usuario        usuário autenticado
     * @return página de indicações
     */
    @Transactional(readOnly = true)
    public Page<IndicacaoResponseDTO> listar(Long oportunidadeId, Long aprendizId, StatusIndicacao status,
                                             Pageable pageable, Usuario usuario) {
        boolean todos = escopoService.leTodosOsAprendizes(usuario);
        Set<Long> cursoIds = todos ? Set.of() : escopoService.cursoIdsNoEscopo(usuario);
        if (!todos && cursoIds.isEmpty()) {
            return Page.empty(pageable);
        }

        Specification<Indicacao> filtro = (raiz, consulta, cb) -> {
            List<Predicate> condicoes = new ArrayList<>();
            Join<Indicacao, Aprendiz> aprendiz = raiz.join("aprendiz");
            if (oportunidadeId != null) {
                condicoes.add(cb.equal(raiz.get("oportunidadeId"), oportunidadeId));
            }
            if (aprendizId != null) {
                condicoes.add(cb.equal(aprendiz.get("id"), aprendizId));
            }
            if (status != null) {
                condicoes.add(cb.equal(raiz.get("status"), status));
            }
            if (!todos) {
                condicoes.add(aprendiz.join("turma").get("curso").get("id").in(cursoIds));
            }
            return cb.and(condicoes.toArray(Predicate[]::new));
        };
        return indicacaoRepository.findAll(filtro, pageable).map(IndicacaoAcompanhamentoService::paraResposta);
    }

    /**
     * Muda o status da indicação seguindo a máquina de estados (RF15-A2).
     *
     * <p>{@code APROVADA}/{@code REPROVADA} não podem ser forçadas enquanto houver entrevista
     * {@code AGENDADA}: o resultado deve vir do registro da entrevista (RF16-A3). Ao aprovar,
     * a oportunidade é finalizada se as vagas aprovadas alcançarem a quantidade (RF17-A3).</p>
     *
     * @param id      identificador da indicação
     * @param novo    status pedido
     * @param usuario usuário autenticado, registrado na auditoria
     * @return indicação atualizada
     * @throws RecursoNaoEncontradoException se a indicação não existir (404)
     * @throws RegraDeNegocioException se a transição não for permitida (422)
     */
    @Transactional
    public IndicacaoResponseDTO alterarStatus(Long id, StatusIndicacao novo, Usuario usuario) {
        Indicacao indicacao = buscar(id);
        StatusIndicacao anterior = indicacao.getStatus();
        exigirTransicao(anterior, novo);

        if ((novo == APROVADA || novo == REPROVADA) && possuiEntrevistaAgendada(indicacao)) {
            throw new RegraDeNegocioException(
                    "A indicação tem entrevista agendada: registre o resultado pela entrevista.");
        }

        exigirRegrasEntreOportunidades(indicacao, novo);

        indicacao.setStatus(novo);
        indicacao = indicacaoRepository.save(indicacao);
        registrarMudanca(indicacao, anterior, usuario, Map.of());

        if (novo == APROVADA) {
            finalizarOportunidadeSeVagasPreenchidas(indicacao.getOportunidadeId());
        }
        return paraResposta(indicacao);
    }

    /**
     * Cancela a indicação ({@code RETIRADA}) com o motivo informado (RF14-A7). Só o
     * coordenador com o aprendiz no escopo pode cancelar.
     *
     * @param id      identificador da indicação
     * @param motivo  motivo do cancelamento
     * @param usuario usuário autenticado
     * @return indicação cancelada
     * @throws RecursoNaoEncontradoException se a indicação não existir (404)
     * @throws ForaDoEscopoException se o aprendiz estiver fora do escopo do usuário (403)
     * @throws RegraDeNegocioException se a indicação já estiver em estado final (422)
     */
    @Transactional
    public IndicacaoResponseDTO cancelar(Long id, String motivo, Usuario usuario) {
        Indicacao indicacao = buscar(id);
        if (!escopoService.podeAcesser(usuario, indicacao.getAprendiz())) {
            throw new ForaDoEscopoException();
        }
        StatusIndicacao anterior = indicacao.getStatus();
        exigirTransicao(anterior, RETIRADA);

        String motivoLimpo = motivo.strip();
        indicacao.setStatus(RETIRADA);
        indicacao.setObservacao(motivoLimpo);
        indicacao = indicacaoRepository.save(indicacao);
        registrarMudanca(indicacao, anterior, usuario, Map.of("motivo", motivoLimpo));
        return paraResposta(indicacao);
    }

    private Indicacao buscar(Long id) {
        return indicacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Indicação não encontrada com id: " + id));
    }

    private static void exigirTransicao(StatusIndicacao anterior, StatusIndicacao novo) {
        if (anterior == null || !TRANSICOES.get(anterior).contains(novo)) {
            throw new RegraDeNegocioException("Transição inválida: " + anterior + " para " + novo + ".");
        }
    }

    private boolean possuiEntrevistaAgendada(Indicacao indicacao) {
        return entrevistaRepository.findByIndicacaoId(indicacao.getId()).stream()
                .anyMatch(entrevista -> entrevista.getStatus() == StatusEntrevista.AGENDADA);
    }

    private void registrarMudanca(Indicacao indicacao, StatusIndicacao anterior, Usuario usuario,
                                  Map<String, Object> dados) {
        String de = anterior == null ? null : anterior.name();
        String para = indicacao.getStatus().name();
        historicoService.registrar("INDICACAO", indicacao.getId(), "STATUS_ALTERADO", usuario, de, para, dados);
        historicoService.registrar("APRENDIZ", indicacao.getAprendiz().getId(), "INDICACAO_STATUS_ALTERADO",
                usuario, de, para, Map.of("indicacaoId", indicacao.getId()));
    }

    /**
     * Mesmas regras do agendamento de entrevista, para a troca de status manual:
     * um aprendiz só pode ter uma vaga (não vai para {@code EM_ENTREVISTA} nem
     * {@code APROVADA} se já foi aprovado em outra) e uma entrevista por vez (não vai
     * para {@code EM_ENTREVISTA} com outra entrevista ainda sem resultado).
     *
     * @param indicacao indicação que vai mudar de status
     * @param novo      status pedido
     * @throws ConflitoException se alguma regra for violada (409)
     */
    private void exigirRegrasEntreOportunidades(Indicacao indicacao, StatusIndicacao novo) {
        if ((novo != EM_ENTREVISTA && novo != APROVADA)
                || indicacao.getAprendiz() == null || indicacao.getAprendiz().getId() == null) {
            return;
        }
        Long aprendizId = indicacao.getAprendiz().getId();
        String nome = indicacao.getAprendiz().getNomeCompleto();

        if (indicacaoRepository.existsByAprendizIdAndStatusAndIdNot(aprendizId, APROVADA, indicacao.getId())) {
            throw new ConflitoException(
                    "O aprendiz " + nome + " já foi aprovado em outra vaga. Um aprendiz só pode ter uma vaga.");
        }
        if (novo == EM_ENTREVISTA
                && indicacaoRepository.existsByAprendizIdAndStatusAndIdNot(aprendizId, EM_ENTREVISTA, indicacao.getId())) {
            throw new ConflitoException(
                    "O aprendiz " + nome + " tem uma entrevista de outra vaga aguardando resultado.");
        }
    }

    /** RF17-A3: vagas aprovadas iguais à quantidade de vagas finalizam a oportunidade. */
    private void finalizarOportunidadeSeVagasPreenchidas(Long oportunidadeId) {
        if (oportunidadeId == null) {
            return;
        }
        oportunidadeRepository.findById(oportunidadeId).ifPresent(oportunidade -> {
            Integer vagas = oportunidade.getQuantidadeVagas();
            if (vagas == null || vagas < 1 || oportunidade.getStatusOportunidade() != StatusOportunidade.ABERTA) {
                return;
            }
            if (indicacaoRepository.countByOportunidadeIdAndStatus(oportunidadeId, APROVADA) >= vagas) {
                oportunidade.setStatusOportunidade(StatusOportunidade.FINALIZADA);
                oportunidadeRepository.save(oportunidade);
            }
        });
    }

    private static IndicacaoResponseDTO paraResposta(Indicacao indicacao) {
        return new IndicacaoResponseDTO(
                indicacao.getId(),
                indicacao.getOportunidadeId(),
                indicacao.getAprendiz().getId(),
                indicacao.getAprendiz().getNomeCompleto(),
                indicacao.getAprendiz().getMatricula(),
                indicacao.getStatus());
    }
}
