package com.example.WEG_Selection.alocacao.controller;

import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import com.example.WEG_Selection.alocacao.service.AlocacaoService;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de {@code PATCH /api/v1/alocacoes/{id}} (spec 005, RF17-A2): atualização
 * parcial e máquina de estados {@code ATIVA → ENCERRADA | CANCELADA}.
 */
@WebMvcTest(AlocacaoController.class)
@Import(SegurancaApiTestConfig.class)
@DisplayName("Alocações · /api/v1/alocacoes")
class AlocacaoControllerTest extends ApiWebMvcTestBase {

    private static final String ALOCACAO = "/api/v1/alocacoes/{id}";

    @MockitoBean
    private AlocacaoService alocacaoService;

    @BeforeEach
    void autenticarGestao() {
        autenticarComo(Role.GESTAO_CTW);
    }

    private static AlocacaoResponseDTO alocacao(StatusAlocacao status) {
        return AlocacaoResponseDTO.builder()
                .id(9L)
                .indicacaoId(5L)
                .areaDestino("Manutenção Elétrica")
                .dataAlocacao(LocalDate.of(2027, 1, 10))
                .status(status)
                .build();
    }

    @Test
    @DisplayName("CT-ALO-01 · PATCH /api/v1/alocacoes/{id} status ENCERRADA → 200 (RF17-A2)")
    void deveRetornar200QuandoEncerrarAlocacaoAtiva() throws Exception {
        when(alocacaoService.atualizar(eq(9L), any())).thenReturn(alocacao(StatusAlocacao.ENCERRADA));

        mockMvc.perform(comJson(patch(ALOCACAO, 9L), "{\"status\": \"ENCERRADA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENCERRADA"));
    }

    @Test
    @DisplayName("CT-ALO-02 · PATCH /api/v1/alocacoes/{id} inexistente → 404 problem+json")
    void deveRetornar404QuandoAlocacaoNaoExistir() throws Exception {
        when(alocacaoService.atualizar(eq(999L), any()))
                .thenThrow(new RecursoNaoEncontradoException("Alocação não encontrada com id: 999"));

        mockMvc.perform(comJson(patch(ALOCACAO, 999L), "{\"areaDestino\": \"Qualidade\"}"))
                .andExpect(problemaJson(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("CT-ALO-03 · PATCH /api/v1/alocacoes/{id} com transição inválida → 422")
    void deveRetornar422QuandoTransicaoForInvalida() throws Exception {
        when(alocacaoService.atualizar(eq(9L), any()))
                .thenThrow(new RegraDeNegocioException("Transição de status inválida para a alocação."));

        mockMvc.perform(comJson(patch(ALOCACAO, 9L), "{\"status\": \"ATIVA\"}"))
                .andExpect(problemaJson(HttpStatus.UNPROCESSABLE_CONTENT));
    }

    @Test
    @DisplayName("CT-ALO-04 · PATCH /api/v1/alocacoes/{id} com status fora do enum (PAUSADA) → 400")
    void deveRetornar400QuandoStatusForInvalido() throws Exception {
        mockMvc.perform(comJson(patch(ALOCACAO, 9L), "{\"status\": \"PAUSADA\"}"))
                .andExpect(status().isBadRequest());

        verify(alocacaoService, never()).atualizar(any(), any());
    }

    @Test
    @DisplayName("CT-ALO-05 · PATCH /api/v1/alocacoes/{id} por Coordenador (sem ALOCACAO_CRIAR) → 403")
    void deveRetornar403QuandoCoordenadorTentarAtualizar() throws Exception {
        autenticarComo(Role.COORDENADOR);

        mockMvc.perform(comJson(patch(ALOCACAO, 9L), "{\"status\": \"ENCERRADA\"}"))
                .andExpect(problemaJson(HttpStatus.FORBIDDEN));

        verify(alocacaoService, never()).atualizar(any(), any());
    }

    @Test
    @DisplayName("CT-ALO-06 · PATCH /api/v1/alocacoes/{id} sem token → 401 problem+json")
    void deveRetornar401QuandoNaoHouverToken() throws Exception {
        mockMvc.perform(patch(ALOCACAO, 9L).contentType("application/json").content("{\"status\": \"ENCERRADA\"}"))
                .andExpect(problemaJson(HttpStatus.UNAUTHORIZED));
    }
}
