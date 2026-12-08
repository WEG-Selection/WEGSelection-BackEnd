package com.example.WEG_Selection.indicacao.service;

import com.example.WEG_Selection.compartilhado.historico.service.HistoricoService;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Anula os outros processos de um aprendiz quando ele é selecionado em uma vaga.
 *
 * <p>Com entrevistas simultâneas, um aprendiz pode estar em processo em várias
 * oportunidades ao mesmo tempo. Quando é selecionado ({@code APROVADA}) em uma delas,
 * as demais indicações em aberto ({@code INDICADA} ou {@code EM_ENTREVISTA}) viram
 * {@code RETIRADA} e as entrevistas ainda {@code AGENDADA} delas viram
 * {@code CANCELADA}. Cada mudança grava histórico (constituição, regra 5).</p>
 *
 * <p>Atende RF16-A7 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Service
@RequiredArgsConstructor
public class AnulacaoProcessosService {

    /** Motivo gravado na indicação anulada e no histórico. */
    public static final String MOTIVO = "SELECIONADO_EM_OUTRA_VAGA";

    private static final Set<StatusIndicacao> EM_ABERTO =
            EnumSet.of(StatusIndicacao.INDICADA, StatusIndicacao.EM_ENTREVISTA);

    private final IndicacaoRepository indicacaoRepository;
    private final EntrevistaRepository entrevistaRepository;
    private final HistoricoService historicoService;

    /**
     * Anula as outras indicações em aberto do aprendiz da indicação selecionada e cancela
     * as entrevistas agendadas delas.
     *
     * @param selecionada indicação que acabou de ficar {@code APROVADA}
     * @param usuario     quem registrou a seleção (pode ser {@code null}); vai para o histórico
     * @return ids das indicações anuladas (vazio se não havia nenhuma)
     */
    @Transactional
    public List<Long> anularOutrosProcessos(Indicacao selecionada, Usuario usuario) {
        if (selecionada == null || selecionada.getId() == null
                || selecionada.getAprendiz() == null || selecionada.getAprendiz().getId() == null) {
            return List.of();
        }

        Long aprendizId = selecionada.getAprendiz().getId();
        List<Indicacao> abertas = indicacaoRepository.findByAprendizIdAndStatusInAndIdNot(
                aprendizId, EM_ABERTO, selecionada.getId());

        List<Long> anuladas = new ArrayList<>();
        for (Indicacao indicacao : abertas) {
            List<Long> entrevistasCanceladas = cancelarEntrevistasAgendadas(indicacao.getId());

            StatusIndicacao anterior = indicacao.getStatus();
            indicacao.setStatus(StatusIndicacao.RETIRADA);
            indicacao.setObservacao("Anulada automaticamente: aprendiz selecionado na oportunidade "
                    + selecionada.getOportunidadeId() + ".");
            indicacaoRepository.save(indicacao);

            registrarHistorico(indicacao, anterior, selecionada, entrevistasCanceladas, usuario);
            anuladas.add(indicacao.getId());
        }
        return anuladas;
    }

    private List<Long> cancelarEntrevistasAgendadas(Long indicacaoId) {
        List<Long> canceladas = new ArrayList<>();
        for (Entrevista entrevista : entrevistaRepository.findByIndicacaoId(indicacaoId)) {
            if (entrevista.getStatus() == StatusEntrevista.AGENDADA) {
                entrevista.setStatus(StatusEntrevista.CANCELADA);
                entrevistaRepository.save(entrevista);
                canceladas.add(entrevista.getId());
            }
        }
        return canceladas;
    }

    private void registrarHistorico(Indicacao anulada, StatusIndicacao anterior, Indicacao selecionada,
                                    List<Long> entrevistasCanceladas, Usuario usuario) {
        String de = anterior == null ? null : anterior.name();
        String para = StatusIndicacao.RETIRADA.name();

        Map<String, Object> dados = new HashMap<>();
        dados.put("motivo", MOTIVO);
        dados.put("indicacaoSelecionadaId", selecionada.getId());
        dados.put("oportunidadeSelecionadaId", selecionada.getOportunidadeId());
        dados.put("entrevistasCanceladas", entrevistasCanceladas);

        historicoService.registrar("INDICACAO", anulada.getId(), "STATUS_ALTERADO", usuario, de, para, dados);
        historicoService.registrar("APRENDIZ", anulada.getAprendiz().getId(), "INDICACAO_STATUS_ALTERADO",
                usuario, de, para, Map.of("indicacaoId", anulada.getId(), "motivo", MOTIVO));
    }
}
