package com.example.WEG_Selection.entrevista.service;

import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.entrevista.dto.EntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.dto.ResultadoEntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.mapper.EntrevistaMapper;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.entrevista.repository.ResultadoEntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.indicacao.service.AnulacaoProcessosService;
import com.example.WEG_Selection.notificacao.service.NotificacaoService;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import org.mockito.ArgumentCaptor;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.ArgumentCaptor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testa as regras de entrevista da spec 005: o agendamento move a indicação de
 * {@code INDICADA} para {@code EM_ENTREVISTA} (RF16-A1) e o resultado atualiza a
 * indicação (RF16-A3), tornando a alocação alcançável.
 *
 * <p>Teste de regra puro, sem Spring nem banco: usa dublês para os repositórios e o
 * mapper (constituição, regra 5).</p>
 */
class EntrevistaServiceTest {

    private static final Long INDICACAO_ID = 15L;
    private static final Long ENTREVISTA_ID = 7L;

    private EntrevistaRepository entrevistaRepository;
    private ResultadoEntrevistaRepository resultadoEntrevistaRepository;
    private IndicacaoRepository indicacaoRepository;
    private NotificacaoService notificacaoService;
    private OportunidadeRepository oportunidadeRepository;
    private EntrevistaService entrevistaService;
    private AnulacaoProcessosService anulacaoProcessosService;

    @BeforeEach
    void setUp() {
        entrevistaRepository = mock(EntrevistaRepository.class);
        resultadoEntrevistaRepository = mock(ResultadoEntrevistaRepository.class);
        indicacaoRepository = mock(IndicacaoRepository.class);
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        EntrevistaMapper entrevistaMapper = mock(EntrevistaMapper.class);
        notificacaoService = mock(NotificacaoService.class);
        oportunidadeRepository = mock(OportunidadeRepository.class);
        anulacaoProcessosService = mock(AnulacaoProcessosService.class);

        entrevistaService = new EntrevistaService(
                entrevistaRepository,
                resultadoEntrevistaRepository,
                indicacaoRepository,
                usuarioRepository,
                entrevistaMapper,
                notificacaoService,
                oportunidadeRepository,
                anulacaoProcessosService
        );
    }

    private Indicacao indicacao(StatusIndicacao status) {
        return Indicacao.builder()
                .id(INDICACAO_ID)
                .status(status)
                .build();
    }

    private Entrevista entrevista(Indicacao indicacao) {
        return Entrevista.builder()
                .id(ENTREVISTA_ID)
                .indicacao(indicacao)
                .status(StatusEntrevista.AGENDADA)
                .build();
    }

    private void prepararRegistroDeResultado(Indicacao indicacao) {
        when(entrevistaRepository.findById(ENTREVISTA_ID)).thenReturn(Optional.of(entrevista(indicacao)));
        when(entrevistaRepository.save(any(Entrevista.class))).thenAnswer(invocacao -> invocacao.getArgument(0));
        when(indicacaoRepository.save(any(Indicacao.class))).thenAnswer(invocacao -> invocacao.getArgument(0));
    }

    @Test
    void rf16_a3_aprovado_atualiza_indicacao_para_aprovada() {
        Indicacao indicacao = indicacao(StatusIndicacao.EM_ENTREVISTA);
        prepararRegistroDeResultado(indicacao);

        entrevistaService.registrarResultado(ENTREVISTA_ID,
                new ResultadoEntrevistaRequestDTO("APROVADO", "Bom desempenho.", null));

        assertEquals(StatusIndicacao.APROVADA, indicacao.getStatus());
        ArgumentCaptor<Entrevista> captor = ArgumentCaptor.forClass(Entrevista.class);
        verify(entrevistaRepository).save(captor.capture());
        assertEquals(StatusEntrevista.APROVADO, captor.getValue().getStatus());
        verify(notificacaoService).notificarAprendizAprovado(INDICACAO_ID);
        verify(notificacaoService, never()).notificarAprendizReprovado(INDICACAO_ID);
    }

    @Test
    void rf16_a7_aprovado_anula_os_outros_processos_do_aprendiz() {
        Indicacao indicacao = indicacao(StatusIndicacao.EM_ENTREVISTA);
        prepararRegistroDeResultado(indicacao);

        entrevistaService.registrarResultado(ENTREVISTA_ID,
                new ResultadoEntrevistaRequestDTO("APROVADO", "Bom desempenho.", null));

        verify(anulacaoProcessosService).anularOutrosProcessos(indicacao, null);
    }

    @Test
    void rf16_a7_reprovado_nao_anula_outros_processos() {
        Indicacao indicacao = indicacao(StatusIndicacao.EM_ENTREVISTA);
        prepararRegistroDeResultado(indicacao);

        entrevistaService.registrarResultado(ENTREVISTA_ID,
                new ResultadoEntrevistaRequestDTO("REPROVADO", null, null));

        verify(anulacaoProcessosService, never()).anularOutrosProcessos(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    private Oportunidade oportunidadeComVagas(int vagas) {
        Oportunidade oportunidade = Oportunidade.builder()
                .id(40L)
                .quantidadeVagas(vagas)
                .statusOportunidade(StatusOportunidade.ABERTA)
                .build();
        when(oportunidadeRepository.findById(40L)).thenReturn(Optional.of(oportunidade));
        return oportunidade;
    }

    @Test
    void rf17_a3_aprovacao_que_preenche_as_vagas_finaliza_a_oportunidade() {
        Indicacao indicacao = indicacao(StatusIndicacao.EM_ENTREVISTA);
        indicacao.setOportunidadeId(40L);
        prepararRegistroDeResultado(indicacao);
        Oportunidade oportunidade = oportunidadeComVagas(2);
        when(indicacaoRepository.countByOportunidadeIdAndStatus(40L, StatusIndicacao.APROVADA)).thenReturn(2L);

        entrevistaService.registrarResultado(ENTREVISTA_ID,
                new ResultadoEntrevistaRequestDTO("APROVADO", "Bom desempenho.", null));

        assertEquals(StatusOportunidade.FINALIZADA, oportunidade.getStatusOportunidade());
        verify(oportunidadeRepository).save(oportunidade);
    }

    @Test
    void rf17_a3_aprovacao_com_vagas_restantes_mantem_a_oportunidade_aberta() {
        Indicacao indicacao = indicacao(StatusIndicacao.EM_ENTREVISTA);
        indicacao.setOportunidadeId(40L);
        prepararRegistroDeResultado(indicacao);
        Oportunidade oportunidade = oportunidadeComVagas(3);
        when(indicacaoRepository.countByOportunidadeIdAndStatus(40L, StatusIndicacao.APROVADA)).thenReturn(1L);

        entrevistaService.registrarResultado(ENTREVISTA_ID,
                new ResultadoEntrevistaRequestDTO("APROVADO", "Bom desempenho.", null));

        assertEquals(StatusOportunidade.ABERTA, oportunidade.getStatusOportunidade());
        verify(oportunidadeRepository, never()).save(any(Oportunidade.class));
    }

    @Test
    void rf16_a3_reprovado_atualiza_indicacao_para_reprovada() {
        Indicacao indicacao = indicacao(StatusIndicacao.EM_ENTREVISTA);
        prepararRegistroDeResultado(indicacao);

        entrevistaService.registrarResultado(ENTREVISTA_ID,
                new ResultadoEntrevistaRequestDTO("REPROVADO", "Perfil incompatível.", null));

        assertEquals(StatusIndicacao.REPROVADA, indicacao.getStatus());
        ArgumentCaptor<Entrevista> captor = ArgumentCaptor.forClass(Entrevista.class);
        verify(entrevistaRepository).save(captor.capture());
        assertEquals(StatusEntrevista.REPROVADO, captor.getValue().getStatus());
        verify(notificacaoService).notificarAprendizReprovado(INDICACAO_ID);
        verify(notificacaoService, never()).notificarAprendizAprovado(INDICACAO_ID);
    }

    @Test
    void rf16_a3_pendente_mantem_indicacao_em_entrevista() {
        Indicacao indicacao = indicacao(StatusIndicacao.EM_ENTREVISTA);
        prepararRegistroDeResultado(indicacao);

        entrevistaService.registrarResultado(ENTREVISTA_ID,
                new ResultadoEntrevistaRequestDTO("PENDENTE", "Aguardando retorno.", null));

        assertEquals(StatusIndicacao.EM_ENTREVISTA, indicacao.getStatus());
        ArgumentCaptor<Entrevista> captor = ArgumentCaptor.forClass(Entrevista.class);
        verify(entrevistaRepository).save(captor.capture());
        assertEquals(StatusEntrevista.AGENDADA, captor.getValue().getStatus());
        verify(notificacaoService, never()).notificarAprendizAprovado(INDICACAO_ID);
        verify(notificacaoService, never()).notificarAprendizReprovado(INDICACAO_ID);
    }

    @Test
    void rf16_a3_resultado_invalido_retorna_422() {
        Indicacao indicacao = indicacao(StatusIndicacao.EM_ENTREVISTA);
        prepararRegistroDeResultado(indicacao);

        assertThrows(RegraDeNegocioException.class, () -> entrevistaService.registrarResultado(
                ENTREVISTA_ID, new ResultadoEntrevistaRequestDTO("TALVEZ", null, null)));
    }

    @Test
    void rf16_a1_agendar_move_indicacao_para_em_entrevista() {
        Indicacao indicacao = indicacao(StatusIndicacao.INDICADA);
        when(indicacaoRepository.findById(INDICACAO_ID)).thenReturn(Optional.of(indicacao));
        when(indicacaoRepository.save(any(Indicacao.class))).thenAnswer(invocacao -> invocacao.getArgument(0));
        when(entrevistaRepository.findByIndicacaoId(INDICACAO_ID)).thenReturn(List.of());
        when(entrevistaRepository.save(any(Entrevista.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        entrevistaService.create(new EntrevistaRequestDTO(
                INDICACAO_ID, null, OffsetDateTime.parse("2026-03-10T14:00:00-03:00"),
                "Sala 2", null, null, null));

        assertEquals(StatusIndicacao.EM_ENTREVISTA, indicacao.getStatus());
    }

    private Entrevista agendarComGestor(String gestorInformado) {
        Indicacao indicacao = indicacao(StatusIndicacao.INDICADA);
        indicacao.setOportunidadeId(40L);
        when(indicacaoRepository.findById(INDICACAO_ID)).thenReturn(Optional.of(indicacao));
        when(indicacaoRepository.save(any(Indicacao.class))).thenAnswer(invocacao -> invocacao.getArgument(0));
        when(entrevistaRepository.findByIndicacaoId(INDICACAO_ID)).thenReturn(List.of());
        when(entrevistaRepository.save(any(Entrevista.class))).thenAnswer(invocacao -> invocacao.getArgument(0));
        when(oportunidadeRepository.findById(40L)).thenReturn(Optional.of(
                Oportunidade.builder().id(40L).responsavelNome("Gestor da Vaga Fictício").build()));

        entrevistaService.create(new EntrevistaRequestDTO(
                INDICACAO_ID, null, OffsetDateTime.parse("2026-03-10T14:00:00-03:00"),
                "Sala 2", gestorInformado, null, null));

        ArgumentCaptor<Entrevista> salva = ArgumentCaptor.forClass(Entrevista.class);
        verify(entrevistaRepository).save(salva.capture());
        return salva.getValue();
    }

    @Test
    void rf16_a1_agendar_sem_gestor_usa_responsavel_da_vaga() {
        assertEquals("Gestor da Vaga Fictício", agendarComGestor("  ").getGestor());
    }

    @Test
    void rf16_a1_agendar_com_gestor_informado_mantem_o_informado() {
        assertEquals("Entrevistador Fictício", agendarComGestor(" Entrevistador Fictício ").getGestor());
    }

    @Test
    void rf16_a1_agendar_sem_indicada_retorna_422() {
        Indicacao indicacao = indicacao(StatusIndicacao.APROVADA);
        when(indicacaoRepository.findById(INDICACAO_ID)).thenReturn(Optional.of(indicacao));

        assertThrows(RegraDeNegocioException.class, () -> entrevistaService.create(
                new EntrevistaRequestDTO(INDICACAO_ID, null, null, null, null, null, null)));
    }

    @Test
    void rf16_a1_agendar_indicacao_ja_com_entrevista_retorna_422() {
        Indicacao indicacao = indicacao(StatusIndicacao.INDICADA);
        when(indicacaoRepository.findById(INDICACAO_ID)).thenReturn(Optional.of(indicacao));
        when(entrevistaRepository.findByIndicacaoId(INDICACAO_ID))
                .thenReturn(List.of(entrevista(indicacao)));

        assertThrows(RegraDeNegocioException.class, () -> entrevistaService.create(
                new EntrevistaRequestDTO(INDICACAO_ID, null, null, null, null, null, null)));
    }

    @Test
    @DisplayName("CT-ENT-30 · resultado final em indicação RETIRADA → 422, indicação não muda (N-13)")
    void resultadoFinalEmIndicacaoNaoEmEntrevistaRetorna422() {
        // Dado
        Indicacao indicacao = indicacao(StatusIndicacao.RETIRADA);
        prepararRegistroDeResultado(indicacao);

        // Quando / Então
        assertThrows(RegraDeNegocioException.class, () -> entrevistaService.registrarResultado(
                ENTREVISTA_ID, new ResultadoEntrevistaRequestDTO("APROVADO", null, null)));
        assertEquals(StatusIndicacao.RETIRADA, indicacao.getStatus());
    }

    @Test
    @DisplayName("CT-ENT-31 · reagendar entrevista já com resultado → 422 (N-13)")
    void reagendarEntrevistaFinalizadaRetorna422() {
        // Dado
        Indicacao indicacao = indicacao(StatusIndicacao.APROVADA);
        Entrevista aprovada = entrevista(indicacao);
        aprovada.setStatus(StatusEntrevista.APROVADO);
        when(entrevistaRepository.findById(ENTREVISTA_ID)).thenReturn(Optional.of(aprovada));

        // Quando / Então
        assertThrows(RegraDeNegocioException.class, () -> entrevistaService.update(ENTREVISTA_ID,
                new EntrevistaRequestDTO(INDICACAO_ID, null, null, "Sala 3", null, null, null)));
        verify(entrevistaRepository, never()).save(any(Entrevista.class));
    }

    @Test
    @DisplayName("CT-ENT-32 · reagendamento que troca a indicação → 422, nada gravado (N-13)")
    void reagendamentoNaoTrocaAIndicacao() {
        // Dado
        Indicacao original = indicacao(StatusIndicacao.EM_ENTREVISTA);
        Indicacao outra = Indicacao.builder().id(INDICACAO_ID + 1).status(StatusIndicacao.INDICADA).build();
        when(entrevistaRepository.findById(ENTREVISTA_ID)).thenReturn(Optional.of(entrevista(original)));
        when(indicacaoRepository.findById(outra.getId())).thenReturn(Optional.of(outra));

        // Quando / Então
        assertThrows(RegraDeNegocioException.class, () -> entrevistaService.update(ENTREVISTA_ID,
                new EntrevistaRequestDTO(outra.getId(), null, null, "Sala 3", null, null, null)));
        verify(entrevistaRepository, never()).save(any(Entrevista.class));
    }

    @Test
    @DisplayName("CT-ENT-33 · reagendamento da entrevista AGENDADA altera local e mantém a indicação (RF16-A2)")
    void reagendamentoAlteraLocal() {
        // Dado
        Indicacao indicacao = indicacao(StatusIndicacao.EM_ENTREVISTA);
        when(entrevistaRepository.findById(ENTREVISTA_ID)).thenReturn(Optional.of(entrevista(indicacao)));
        when(indicacaoRepository.findById(INDICACAO_ID)).thenReturn(Optional.of(indicacao));
        when(entrevistaRepository.save(any(Entrevista.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        // Quando
        entrevistaService.update(ENTREVISTA_ID,
                new EntrevistaRequestDTO(INDICACAO_ID, null, null, "Sala 3", null, null, null));

        // Então
        ArgumentCaptor<Entrevista> salva = ArgumentCaptor.forClass(Entrevista.class);
        verify(entrevistaRepository).save(salva.capture());
        assertEquals("Sala 3", salva.getValue().getLocalEntrevista());
        assertEquals(INDICACAO_ID, salva.getValue().getIndicacao().getId());
    }
}
