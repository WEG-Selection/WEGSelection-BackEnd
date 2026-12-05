package com.example.WEG_Selection.entrevista.service;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.compartilhado.exception.ConflitoException;
import com.example.WEG_Selection.entrevista.dto.EntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.mapper.EntrevistaMapper;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.entrevista.repository.ResultadoEntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.indicacao.service.AnulacaoProcessosService;
import com.example.WEG_Selection.notificacao.service.NotificacaoService;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
 * Regras entre oportunidades no agendamento de entrevista: um aprendiz só pode ter uma
 * vaga, mas pode ter entrevistas simultâneas em vagas diferentes (RF16-A6). Teste de
 * regra puro, com dublês.
 */
class EntrevistaRegrasEntreOportunidadesTest {

    private static final Long INDICACAO_ID = 30L;
    private static final Long APRENDIZ_ID = 9L;

    private EntrevistaRepository entrevistaRepository;
    private IndicacaoRepository indicacaoRepository;
    private EntrevistaService entrevistaService;
    private Indicacao indicacao;

    @BeforeEach
    void setUp() {
        entrevistaRepository = mock(EntrevistaRepository.class);
        indicacaoRepository = mock(IndicacaoRepository.class);

        entrevistaService = new EntrevistaService(
                entrevistaRepository,
                mock(ResultadoEntrevistaRepository.class),
                indicacaoRepository,
                mock(UsuarioRepository.class),
                mock(EntrevistaMapper.class),
                mock(NotificacaoService.class),
                mock(OportunidadeRepository.class),
                mock(AnulacaoProcessosService.class)
        );

        // Dado: indicação INDICADA de um aprendiz, sem entrevista ainda
        indicacao = Indicacao.builder()
                .id(INDICACAO_ID)
                .status(StatusIndicacao.INDICADA)
                .aprendiz(Aprendiz.builder().id(APRENDIZ_ID).nomeCompleto("Aprendiz Fictício").build())
                .build();
        when(indicacaoRepository.findById(INDICACAO_ID)).thenReturn(Optional.of(indicacao));
        when(indicacaoRepository.save(any(Indicacao.class))).thenAnswer(inv -> inv.getArgument(0));
        when(entrevistaRepository.findByIndicacaoId(INDICACAO_ID)).thenReturn(List.of());
        when(entrevistaRepository.save(any(Entrevista.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private void agendar() {
        entrevistaService.create(new EntrevistaRequestDTO(
                INDICACAO_ID, null, OffsetDateTime.parse("2026-11-23T14:00:00-03:00"),
                "Sala 1", null, null, null));
    }

    @Test
    @DisplayName("RN-UMA-VAGA: aprendiz já aprovado em outra vaga não pode ter entrevista agendada")
    void agendar_recusa_aprendiz_ja_aprovado_em_outra_vaga() {
        // Dado
        when(indicacaoRepository.existsByAprendizIdAndStatus(APRENDIZ_ID, StatusIndicacao.APROVADA))
                .thenReturn(true);

        // Quando / Então
        assertThrows(ConflitoException.class, this::agendar);
        assertEquals(StatusIndicacao.INDICADA, indicacao.getStatus());
        verify(entrevistaRepository, never()).save(any(Entrevista.class));
    }

    @Test
    @DisplayName("RF16-A6: com outra entrevista de outra vaga sem resultado, a nova é agendada")
    void rf16_a6_agendar_permite_entrevistas_simultaneas_em_vagas_diferentes() {
        // Dado: outra indicação do aprendiz já EM_ENTREVISTA
        when(indicacaoRepository.existsByAprendizIdAndStatusAndIdNot(
                APRENDIZ_ID, StatusIndicacao.EM_ENTREVISTA, INDICACAO_ID)).thenReturn(true);

        // Quando
        agendar();

        // Então
        assertEquals(StatusIndicacao.EM_ENTREVISTA, indicacao.getStatus());
        verify(entrevistaRepository).save(any(Entrevista.class));
    }

    @Test
    @DisplayName("RF16-A6: indicado em várias vagas, sem entrevista pendente, pode agendar")
    void agendar_permite_quando_nao_ha_outra_entrevista_nem_aprovacao() {
        // Dado: nenhuma aprovação e nenhuma outra entrevista pendente (padrão dos dublês)

        // Quando
        agendar();

        // Então
        assertEquals(StatusIndicacao.EM_ENTREVISTA, indicacao.getStatus());
    }
}
