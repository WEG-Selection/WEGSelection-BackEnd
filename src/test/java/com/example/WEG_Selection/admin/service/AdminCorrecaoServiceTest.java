package com.example.WEG_Selection.admin.service;

import com.example.WEG_Selection.admin.dto.CorrecaoResponseDTO;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.compartilhado.historico.model.Historico;
import com.example.WEG_Selection.compartilhado.historico.repository.HistoricoRepository;
import com.example.WEG_Selection.compartilhado.historico.service.HistoricoService;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.ResultadoEntrevista;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.indicacao.service.AnulacaoProcessosService;
import com.example.WEG_Selection.notificacao.service.NotificacaoService;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Correções do administrador (RF23, specs/009-correcoes-do-administrador). Teste de regra
 * puro, com dublês.
 */
class AdminCorrecaoServiceTest {

    private static final Long APRENDIZ_ID = 9L;
    private static final Long OPORTUNIDADE_ID = 100L;

    private EntrevistaRepository entrevistaRepository;
    private IndicacaoRepository indicacaoRepository;
    private OportunidadeRepository oportunidadeRepository;
    private HistoricoRepository historicoRepository;
    private HistoricoService historicoService;
    private AnulacaoProcessosService anulacaoProcessosService;
    private NotificacaoService notificacaoService;
    private AdminCorrecaoService service;
    private Aprendiz aprendiz;

    @BeforeEach
    void setUp() {
        entrevistaRepository = mock(EntrevistaRepository.class);
        indicacaoRepository = mock(IndicacaoRepository.class);
        oportunidadeRepository = mock(OportunidadeRepository.class);
        historicoRepository = mock(HistoricoRepository.class);
        historicoService = mock(HistoricoService.class);
        anulacaoProcessosService = mock(AnulacaoProcessosService.class);
        notificacaoService = mock(NotificacaoService.class);
        service = new AdminCorrecaoService(entrevistaRepository, indicacaoRepository, oportunidadeRepository,
                historicoRepository, historicoService, anulacaoProcessosService, notificacaoService);
        aprendiz = Aprendiz.builder().id(APRENDIZ_ID).nomeCompleto("Aprendiz Fictício").build();
    }

    private Indicacao indicacao(Long id, Long oportunidadeId, StatusIndicacao status) {
        return Indicacao.builder().id(id).oportunidadeId(oportunidadeId).aprendiz(aprendiz).status(status).build();
    }

    private Entrevista entrevistaDecidida(Long id, Indicacao indicacao, StatusEntrevista status) {
        Entrevista entrevista = Entrevista.builder().id(id).indicacao(indicacao).status(status).build();
        entrevista.setResultado(ResultadoEntrevista.builder().entrevista(entrevista).resultado(status.name()).build());
        when(entrevistaRepository.findById(id)).thenReturn(Optional.of(entrevista));
        return entrevista;
    }

    private Oportunidade oportunidade(Long id, StatusOportunidade status, Integer vagas) {
        Oportunidade oportunidade = Oportunidade.builder().id(id).statusOportunidade(status).quantidadeVagas(vagas).build();
        when(oportunidadeRepository.findById(id)).thenReturn(Optional.of(oportunidade));
        return oportunidade;
    }

    @Test
    @DisplayName("RF23-A1: só corrige entrevista que já tem resultado")
    void rf23_a1_entrevista_agendada_nao_pode_ser_corrigida() {
        Indicacao indicacao = indicacao(1L, OPORTUNIDADE_ID, StatusIndicacao.EM_ENTREVISTA);
        Entrevista agendada = Entrevista.builder().id(10L).indicacao(indicacao).status(StatusEntrevista.AGENDADA).build();
        when(entrevistaRepository.findById(10L)).thenReturn(Optional.of(agendada));

        assertThrows(RegraDeNegocioException.class,
                () -> service.corrigirResultadoEntrevista(10L, "REPROVADO", "engano", false, null));
    }

    @Test
    @DisplayName("RF23-A1: recusa corrigir para o mesmo resultado e exige motivo")
    void rf23_a1_mesmo_resultado_ou_sem_motivo_retorna_422() {
        Indicacao indicacao = indicacao(1L, OPORTUNIDADE_ID, StatusIndicacao.REPROVADA);
        entrevistaDecidida(10L, indicacao, StatusEntrevista.REPROVADO);

        assertThrows(RegraDeNegocioException.class,
                () -> service.corrigirResultadoEntrevista(10L, "reprovado", "engano", false, null));
        assertThrows(RegraDeNegocioException.class,
                () -> service.corrigirResultadoEntrevista(10L, "PENDENTE", "  ", false, null));
    }

    @Test
    @DisplayName("RF23-A2: PENDENTE volta a entrevista para AGENDADA, apaga o resultado e a indicação volta a EM_ENTREVISTA")
    void rf23_a2_pendente_volta_para_agendada() {
        Indicacao indicacao = indicacao(1L, OPORTUNIDADE_ID, StatusIndicacao.REPROVADA);
        Entrevista entrevista = entrevistaDecidida(10L, indicacao, StatusEntrevista.REPROVADO);

        CorrecaoResponseDTO resposta = service.corrigirResultadoEntrevista(10L, "PENDENTE", "Registrado errado", true, null);

        assertEquals(StatusEntrevista.AGENDADA, entrevista.getStatus());
        assertNull(entrevista.getResultado());
        assertEquals(StatusIndicacao.EM_ENTREVISTA, indicacao.getStatus());
        assertEquals("AGENDADA", resposta.statusNovo());
        assertEquals(false, resposta.aprendizNotificado());
        verify(notificacaoService, never()).notificarAprendizReprovado(anyLong());
        verify(historicoService).registrar(eq("ENTREVISTA"), eq(10L), eq("RESULTADO_CORRIGIDO"), any(),
                eq("REPROVADO"), eq("AGENDADA"), anyMap());
    }

    @Test
    @DisplayName("RF23-A3: tirar a seleção devolve as indicações anuladas por ela e reagenda as entrevistas canceladas")
    void rf23_a3_desfazer_selecao_restaura_processos_anulados() {
        Indicacao selecionada = indicacao(1L, OPORTUNIDADE_ID, StatusIndicacao.APROVADA);
        Entrevista entrevista = entrevistaDecidida(10L, selecionada, StatusEntrevista.APROVADO);
        Indicacao anulada = indicacao(2L, 200L, StatusIndicacao.RETIRADA);
        Indicacao retiradaPeloCoordenador = indicacao(3L, 300L, StatusIndicacao.RETIRADA);
        Entrevista cancelada = Entrevista.builder().id(20L).indicacao(anulada).status(StatusEntrevista.CANCELADA).build();

        oportunidade(OPORTUNIDADE_ID, StatusOportunidade.ABERTA, 2);
        oportunidade(200L, StatusOportunidade.ABERTA, 1);
        oportunidade(300L, StatusOportunidade.ABERTA, 1);
        when(indicacaoRepository.findByAprendizId(APRENDIZ_ID)).thenReturn(List.of(selecionada, anulada, retiradaPeloCoordenador));
        when(historicoRepository.findByEntidadeTipoAndEntidadeIdOrderByCriadoEmDescIdDesc("INDICACAO", 2L))
                .thenReturn(List.of(Historico.builder().evento("STATUS_ALTERADO").statusAnterior("EM_ENTREVISTA")
                        .statusNovo("RETIRADA").dados(Map.of("motivo", AnulacaoProcessosService.MOTIVO,
                                "indicacaoSelecionadaId", 1, "entrevistasCanceladas", List.of(20))).build()));
        when(historicoRepository.findByEntidadeTipoAndEntidadeIdOrderByCriadoEmDescIdDesc("INDICACAO", 3L))
                .thenReturn(List.of(Historico.builder().evento("STATUS_ALTERADO").statusAnterior("INDICADA")
                        .statusNovo("RETIRADA").dados(Map.of("motivo", "Vaga não combina")).build()));
        when(entrevistaRepository.findById(20L)).thenReturn(Optional.of(cancelada));

        CorrecaoResponseDTO resposta = service.corrigirResultadoEntrevista(10L, "REPROVADO", "Gestor confundiu", false, null);

        assertEquals(StatusEntrevista.REPROVADO, entrevista.getStatus());
        assertEquals(StatusIndicacao.REPROVADA, selecionada.getStatus());
        assertEquals(StatusIndicacao.EM_ENTREVISTA, anulada.getStatus());
        assertEquals(StatusEntrevista.AGENDADA, cancelada.getStatus());
        assertEquals(StatusIndicacao.RETIRADA, retiradaPeloCoordenador.getStatus());
        assertEquals(List.of(2L), resposta.indicacoesRestauradas());
        verify(anulacaoProcessosService, never()).anularOutrosProcessos(any(), any());
    }

    @Test
    @DisplayName("RF23-A3: tirar a seleção reabre a oportunidade finalizada por vagas preenchidas")
    void rf23_a3_desfazer_selecao_reabre_oportunidade() {
        Indicacao selecionada = indicacao(1L, OPORTUNIDADE_ID, StatusIndicacao.APROVADA);
        entrevistaDecidida(10L, selecionada, StatusEntrevista.APROVADO);
        Oportunidade finalizada = oportunidade(OPORTUNIDADE_ID, StatusOportunidade.FINALIZADA, 1);
        when(indicacaoRepository.findByAprendizId(APRENDIZ_ID)).thenReturn(List.of(selecionada));
        when(indicacaoRepository.countByOportunidadeIdAndStatus(OPORTUNIDADE_ID, StatusIndicacao.APROVADA)).thenReturn(0L);

        CorrecaoResponseDTO resposta = service.corrigirResultadoEntrevista(10L, "PENDENTE", "Engano", false, null);

        assertEquals(StatusOportunidade.ABERTA, finalizada.getStatusOportunidade());
        assertEquals(OPORTUNIDADE_ID, resposta.oportunidadeReaberta());
    }

    @Test
    @DisplayName("RF23-A4: virar seleção anula os outros processos e avisa o aprendiz só se pedido")
    void rf23_a4_virar_selecao_aplica_regras_do_registro_normal() {
        Indicacao indicacao = indicacao(1L, OPORTUNIDADE_ID, StatusIndicacao.REPROVADA);
        Entrevista entrevista = entrevistaDecidida(10L, indicacao, StatusEntrevista.REPROVADO);
        oportunidade(OPORTUNIDADE_ID, StatusOportunidade.ABERTA, 2);
        when(indicacaoRepository.countByOportunidadeIdAndStatus(OPORTUNIDADE_ID, StatusIndicacao.APROVADA)).thenReturn(0L);
        when(anulacaoProcessosService.anularOutrosProcessos(indicacao, null)).thenReturn(List.of(5L));

        CorrecaoResponseDTO resposta = service.corrigirResultadoEntrevista(10L, "APROVADO", "Gestor aprovou", true, null);

        assertEquals(StatusEntrevista.APROVADO, entrevista.getStatus());
        assertEquals("APROVADO", entrevista.getResultado().getResultado());
        assertTrue(entrevista.getResultado().getObservacao().contains("Gestor aprovou"));
        assertEquals(StatusIndicacao.APROVADA, indicacao.getStatus());
        assertEquals(List.of(5L), resposta.indicacoesAnuladas());
        assertTrue(resposta.aprendizNotificado());
        verify(notificacaoService).notificarAprendizAprovado(1L);
    }

    @Test
    @DisplayName("RF23-A4: não seleciona aprendiz já selecionado em outra vaga nem com vagas preenchidas")
    void rf23_a4_bloqueia_selecao_invalida() {
        Indicacao indicacao = indicacao(1L, OPORTUNIDADE_ID, StatusIndicacao.REPROVADA);
        entrevistaDecidida(10L, indicacao, StatusEntrevista.REPROVADO);
        oportunidade(OPORTUNIDADE_ID, StatusOportunidade.ABERTA, 1);

        when(indicacaoRepository.existsByAprendizIdAndStatusAndIdNot(APRENDIZ_ID, StatusIndicacao.APROVADA, 1L)).thenReturn(true);
        assertThrows(RegraDeNegocioException.class,
                () -> service.corrigirResultadoEntrevista(10L, "APROVADO", "engano", false, null));

        when(indicacaoRepository.existsByAprendizIdAndStatusAndIdNot(APRENDIZ_ID, StatusIndicacao.APROVADA, 1L)).thenReturn(false);
        when(indicacaoRepository.countByOportunidadeIdAndStatus(OPORTUNIDADE_ID, StatusIndicacao.APROVADA)).thenReturn(1L);
        assertThrows(RegraDeNegocioException.class,
                () -> service.corrigirResultadoEntrevista(10L, "APROVADO", "engano", false, null));
        assertEquals(StatusIndicacao.REPROVADA, indicacao.getStatus());
    }

    @Test
    @DisplayName("RF23-A6: desfazer a indicação retira e cancela as entrevistas agendadas")
    void rf23_a6_desfazer_indicacao_em_aberto() {
        Indicacao indicacao = indicacao(1L, OPORTUNIDADE_ID, StatusIndicacao.EM_ENTREVISTA);
        Entrevista agendada = Entrevista.builder().id(10L).indicacao(indicacao).status(StatusEntrevista.AGENDADA).build();
        when(indicacaoRepository.findById(1L)).thenReturn(Optional.of(indicacao));
        when(entrevistaRepository.findByIndicacaoId(1L)).thenReturn(List.of(agendada));

        CorrecaoResponseDTO resposta = service.desfazerIndicacao(1L, "Vaga errada", null);

        assertEquals(StatusIndicacao.RETIRADA, indicacao.getStatus());
        assertEquals(StatusEntrevista.CANCELADA, agendada.getStatus());
        assertTrue(indicacao.getObservacao().contains("Vaga errada"));
        assertEquals(List.of(10L), resposta.entrevistasCanceladas());
        verify(historicoService).registrar(eq("INDICACAO"), eq(1L), eq("STATUS_ALTERADO"), any(),
                eq("EM_ENTREVISTA"), eq("RETIRADA"), anyMap());
    }

    @Test
    @DisplayName("RF23-A6: indicação com resultado ou já retirada não pode ser desfeita")
    void rf23_a6_indicacao_decidida_nao_pode_ser_desfeita() {
        when(indicacaoRepository.findById(1L)).thenReturn(Optional.of(indicacao(1L, OPORTUNIDADE_ID, StatusIndicacao.APROVADA)));
        when(indicacaoRepository.findById(2L)).thenReturn(Optional.of(indicacao(2L, OPORTUNIDADE_ID, StatusIndicacao.RETIRADA)));

        assertThrows(RegraDeNegocioException.class, () -> service.desfazerIndicacao(1L, "engano", null));
        assertThrows(RegraDeNegocioException.class, () -> service.desfazerIndicacao(2L, "engano", null));
    }
}
