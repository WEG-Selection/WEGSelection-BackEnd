package com.example.WEG_Selection.alocacao.service;

import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.alocacao.dto.AtualizarAlocacaoRequestDTO;
import com.example.WEG_Selection.alocacao.mapper.AlocacaoMapper;
import com.example.WEG_Selection.alocacao.model.Alocacao;
import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import com.example.WEG_Selection.alocacao.repository.AlocacaoRepository;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Testa a atualização/encerramento da alocação (RF17-A2): as transições válidas
 * ({@code ATIVA} → {@code ENCERRADA} | {@code CANCELADA}) e a rejeição das demais
 * (spec 005).
 *
 * <p>Teste de regra puro, sem Spring nem banco: usa dublês para os repositórios e o
 * {@link AlocacaoMapper} real (constituição, regra 5).</p>
 */
class AlocacaoServiceTest {

    private static final Long ALOCACAO_ID = 1L;

    private AlocacaoRepository alocacaoRepository;
    private UsuarioRepository usuarioRepository;
    private AlocacaoService alocacaoService;

    @BeforeEach
    void setUp() {
        alocacaoRepository = mock(AlocacaoRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        alocacaoService = new AlocacaoService(alocacaoRepository, usuarioRepository, new AlocacaoMapper());
    }

    private Alocacao alocacao(StatusAlocacao status) {
        return Alocacao.builder()
                .id(ALOCACAO_ID)
                .areaDestino("Célula A")
                .dataAlocacao(LocalDate.parse("2026-02-01"))
                .status(status)
                .build();
    }

    @Test
    void rf17_a2_alocacao_inexistente_retorna_404() {
        when(alocacaoRepository.findById(ALOCACAO_ID)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> alocacaoService.atualizar(ALOCACAO_ID, new AtualizarAlocacaoRequestDTO(null, null, null, null)));
    }

    @Test
    void rf17_a2_ativa_para_encerrada_e_valida() {
        when(alocacaoRepository.findById(ALOCACAO_ID)).thenReturn(Optional.of(alocacao(StatusAlocacao.ATIVA)));
        when(alocacaoRepository.save(any(Alocacao.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        AlocacaoResponseDTO resposta = alocacaoService.atualizar(
                ALOCACAO_ID, new AtualizarAlocacaoRequestDTO(null, null, null, StatusAlocacao.ENCERRADA));

        assertEquals(StatusAlocacao.ENCERRADA, resposta.status());
    }

    @Test
    void rf17_a2_ativa_para_cancelada_e_valida() {
        when(alocacaoRepository.findById(ALOCACAO_ID)).thenReturn(Optional.of(alocacao(StatusAlocacao.ATIVA)));
        when(alocacaoRepository.save(any(Alocacao.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        AlocacaoResponseDTO resposta = alocacaoService.atualizar(
                ALOCACAO_ID, new AtualizarAlocacaoRequestDTO(null, null, null, StatusAlocacao.CANCELADA));

        assertEquals(StatusAlocacao.CANCELADA, resposta.status());
    }

    @Test
    void rf17_a2_encerrada_para_cancelada_e_invalida_retorna_422() {
        when(alocacaoRepository.findById(ALOCACAO_ID)).thenReturn(Optional.of(alocacao(StatusAlocacao.ENCERRADA)));

        assertThrows(RegraDeNegocioException.class, () -> alocacaoService.atualizar(
                ALOCACAO_ID, new AtualizarAlocacaoRequestDTO(null, null, null, StatusAlocacao.CANCELADA)));
    }

    @Test
    void rf17_a2_ativa_para_ativa_e_invalida_retorna_422() {
        when(alocacaoRepository.findById(ALOCACAO_ID)).thenReturn(Optional.of(alocacao(StatusAlocacao.ATIVA)));

        assertThrows(RegraDeNegocioException.class, () -> alocacaoService.atualizar(
                ALOCACAO_ID, new AtualizarAlocacaoRequestDTO(null, null, null, StatusAlocacao.ATIVA)));
    }

    @Test
    void rf17_a2_atualiza_area_e_data_sem_mudar_status() {
        when(alocacaoRepository.findById(ALOCACAO_ID)).thenReturn(Optional.of(alocacao(StatusAlocacao.ATIVA)));
        when(alocacaoRepository.save(any(Alocacao.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        AlocacaoResponseDTO resposta = alocacaoService.atualizar(ALOCACAO_ID,
                new AtualizarAlocacaoRequestDTO("Célula B", LocalDate.parse("2026-03-15"), null, null));

        assertEquals("Célula B", resposta.areaDestino());
        assertEquals(LocalDate.parse("2026-03-15"), resposta.dataAlocacao());
        assertEquals(StatusAlocacao.ATIVA, resposta.status());
    }
}
