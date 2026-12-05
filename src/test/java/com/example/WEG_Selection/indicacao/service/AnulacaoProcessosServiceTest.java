package com.example.WEG_Selection.indicacao.service;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.compartilhado.historico.service.HistoricoService;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Anulação dos outros processos quando o aprendiz é selecionado em uma vaga (RF16-A7,
 * specs/005-indicacoes-entrevistas-alocacao). Teste de regra puro, com dublês.
 */
class AnulacaoProcessosServiceTest {

    private static final Long APRENDIZ_ID = 9L;

    private IndicacaoRepository indicacaoRepository;
    private EntrevistaRepository entrevistaRepository;
    private HistoricoService historicoService;
    private AnulacaoProcessosService service;
    private Aprendiz aprendiz;
    private Indicacao selecionada;

    @BeforeEach
    void setUp() {
        indicacaoRepository = mock(IndicacaoRepository.class);
        entrevistaRepository = mock(EntrevistaRepository.class);
        historicoService = mock(HistoricoService.class);
        service = new AnulacaoProcessosService(indicacaoRepository, entrevistaRepository, historicoService);

        aprendiz = Aprendiz.builder().id(APRENDIZ_ID).nomeCompleto("Aprendiz Fictício").build();
        selecionada = Indicacao.builder()
                .id(1L).oportunidadeId(100L).aprendiz(aprendiz).status(StatusIndicacao.APROVADA).build();
    }

    private Indicacao indicacao(Long id, Long oportunidadeId, StatusIndicacao status) {
        return Indicacao.builder().id(id).oportunidadeId(oportunidadeId).aprendiz(aprendiz).status(status).build();
    }

    @Test
    @DisplayName("RF16-A7: indicações em aberto viram RETIRADA e entrevistas agendadas viram CANCELADA")
    void rf16_a7_anula_indicacoes_em_aberto_e_cancela_entrevistas_agendadas() {
        // Dado: uma indicação EM_ENTREVISTA (com entrevista agendada) e uma INDICADA em outras vagas
        Indicacao emEntrevista = indicacao(2L, 200L, StatusIndicacao.EM_ENTREVISTA);
        Indicacao indicada = indicacao(3L, 300L, StatusIndicacao.INDICADA);
        Entrevista agendada = Entrevista.builder().id(20L).indicacao(emEntrevista).status(StatusEntrevista.AGENDADA).build();

        when(indicacaoRepository.findByAprendizIdAndStatusInAndIdNot(
                APRENDIZ_ID, EnumSet.of(StatusIndicacao.INDICADA, StatusIndicacao.EM_ENTREVISTA), 1L))
                .thenReturn(List.of(emEntrevista, indicada));
        when(entrevistaRepository.findByIndicacaoId(2L)).thenReturn(List.of(agendada));
        when(entrevistaRepository.findByIndicacaoId(3L)).thenReturn(List.of());

        // Quando
        List<Long> anuladas = service.anularOutrosProcessos(selecionada, null);

        // Então
        assertEquals(List.of(2L, 3L), anuladas);
        assertEquals(StatusIndicacao.RETIRADA, emEntrevista.getStatus());
        assertEquals(StatusIndicacao.RETIRADA, indicada.getStatus());
        assertEquals(StatusEntrevista.CANCELADA, agendada.getStatus());
        assertTrue(emEntrevista.getObservacao().contains("100"));
        verify(entrevistaRepository).save(agendada);
        verify(indicacaoRepository).save(emEntrevista);
        verify(indicacaoRepository).save(indicada);
    }

    @Test
    @DisplayName("RF16-A7: cada indicação anulada grava histórico da indicação e do aprendiz")
    void rf16_a7_grava_historico_de_cada_anulacao() {
        // Dado
        Indicacao indicada = indicacao(3L, 300L, StatusIndicacao.INDICADA);
        when(indicacaoRepository.findByAprendizIdAndStatusInAndIdNot(eq(APRENDIZ_ID), any(), eq(1L)))
                .thenReturn(List.of(indicada));
        when(entrevistaRepository.findByIndicacaoId(3L)).thenReturn(List.of());

        // Quando
        service.anularOutrosProcessos(selecionada, null);

        // Então
        verify(historicoService).registrar(eq("INDICACAO"), eq(3L), eq("STATUS_ALTERADO"), any(),
                eq("INDICADA"), eq("RETIRADA"), anyMap());
        verify(historicoService).registrar(eq("APRENDIZ"), eq(APRENDIZ_ID), eq("INDICACAO_STATUS_ALTERADO"), any(),
                eq("INDICADA"), eq("RETIRADA"), anyMap());
    }

    @Test
    @DisplayName("RF16-A7: entrevista que já tem resultado não é alterada")
    void rf16_a7_nao_altera_entrevista_com_resultado() {
        // Dado
        Indicacao emEntrevista = indicacao(2L, 200L, StatusIndicacao.EM_ENTREVISTA);
        Entrevista reprovada = Entrevista.builder().id(21L).indicacao(emEntrevista).status(StatusEntrevista.REPROVADO).build();
        when(indicacaoRepository.findByAprendizIdAndStatusInAndIdNot(eq(APRENDIZ_ID), any(), eq(1L)))
                .thenReturn(List.of(emEntrevista));
        when(entrevistaRepository.findByIndicacaoId(2L)).thenReturn(List.of(reprovada));

        // Quando
        service.anularOutrosProcessos(selecionada, null);

        // Então
        assertEquals(StatusEntrevista.REPROVADO, reprovada.getStatus());
        verify(entrevistaRepository, never()).save(any(Entrevista.class));
    }

    @Test
    @DisplayName("RF16-A7: sem outros processos em aberto, nada muda")
    void rf16_a7_sem_outros_processos_nao_altera_nada() {
        // Dado
        when(indicacaoRepository.findByAprendizIdAndStatusInAndIdNot(eq(APRENDIZ_ID), any(), eq(1L)))
                .thenReturn(List.of());

        // Quando
        List<Long> anuladas = service.anularOutrosProcessos(selecionada, null);

        // Então
        assertTrue(anuladas.isEmpty());
        verify(indicacaoRepository, never()).save(any(Indicacao.class));
        verify(historicoService, never()).registrar(any(), any(), any(), any(), any(), any(), anyMap());
    }
}
