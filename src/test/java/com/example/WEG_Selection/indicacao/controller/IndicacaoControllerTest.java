package com.example.WEG_Selection.indicacao.controller;

import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.indicacao.dto.DashboardResponseDTO;
import com.example.WEG_Selection.indicacao.dto.IndicacaoResponseDTO;
import com.example.WEG_Selection.indicacao.dto.MetricasGeraisDTO;
import com.example.WEG_Selection.indicacao.dto.OportunidadesResumoDTO;
import com.example.WEG_Selection.indicacao.dto.SituacaoAprendizDTO;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.service.IndicacaoService;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de {@code /api/v1/indicacoes} (spec 005: RF14 indicação, RF17 alocação;
 * spec 006: RF18 dashboard). Este é o fluxo principal do produto e o único módulo que
 * já usa {@code @PreAuthorize}; aqui se verifica que a autorização funciona (403) e que a
 * validação do corpo barra entradas inválidas (400) antes de chegar ao serviço.
 */
@WebMvcTest(IndicacaoController.class)
@Import(SegurancaApiTestConfig.class)
@DisplayName("Indicações · /api/v1/indicacoes")
class IndicacaoControllerTest extends ApiWebMvcTestBase {

    private static final String INDICACOES = "/api/v1/indicacoes";

    @MockitoBean
    private IndicacaoService indicacaoService;

    private static IndicacaoResponseDTO indicacao(long id) {
        return new IndicacaoResponseDTO(id, 20L, 7L, "Aprendiz Fictício", "FIC-2026-07", StatusIndicacao.INDICADA);
    }

    private static AlocacaoResponseDTO alocacao(long id) {
        return AlocacaoResponseDTO.builder()
                .id(id)
                .indicacaoId(5L)
                .areaDestino("Manutenção Elétrica")
                .dataAlocacao(LocalDate.of(2027, 1, 10))
                .status(StatusAlocacao.ATIVA)
                .build();
    }

    private static String corpoAlocacao(String area, String data) {
        return """
                {"areaDestino": %s, "dataAlocacao": %s, "observacoes": "Alocação fictícia"}
                """.formatted(area, data);
    }

    @Test
    @DisplayName("CT-IND-01 · GET /api/v1/indicacoes/aprendizes-elegiveis (Coordenador) → 200 lista")
    void deveRetornar200QuandoListarAprendizesElegiveis() throws Exception {
        autenticarComo(Role.COORDENADOR);
        when(indicacaoService.listarAprendizesElegiveisParaIndicacao()).thenReturn(List.of());

        mockMvc.perform(comToken(get(INDICACOES + "/aprendizes-elegiveis")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("CT-IND-02 · POST /api/v1/indicacoes válido (Coordenador) → 201 (RF14-A1)")
    void deveRetornar201QuandoIndicacaoForValida() throws Exception {
        autenticarComo(Role.COORDENADOR);
        when(indicacaoService.criarIndicacao(any())).thenReturn(indicacao(1L));

        mockMvc.perform(comJson(post(INDICACOES), "{\"oportunidadeId\": 20, \"aprendizId\": 7}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("INDICADA"))
                .andExpect(jsonPath("$.aprendizId").value(7));
    }

    @ParameterizedTest(name = "CT-IND-03 · POST /api/v1/indicacoes com corpo {0} → 400")
    @ValueSource(strings = {
            "{\"oportunidadeId\": null, \"aprendizId\": 7}",
            "{\"oportunidadeId\": 20, \"aprendizId\": null}",
            "{}"
    })
    void deveRetornar400QuandoIdsObrigatoriosForemNulos(String corpo) throws Exception {
        autenticarComo(Role.COORDENADOR);

        mockMvc.perform(comJson(post(INDICACOES), corpo))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));

        verify(indicacaoService, never()).criarIndicacao(any());
    }

    @Test
    @DisplayName("CT-IND-04 · POST /api/v1/indicacoes com aprendizId não numérico → 400")
    void deveRetornar400QuandoAprendizIdNaoForNumerico() throws Exception {
        autenticarComo(Role.COORDENADOR);

        mockMvc.perform(comJson(post(INDICACOES), "{\"oportunidadeId\": 20, \"aprendizId\": \"sete\"}"))
                .andExpect(status().isBadRequest());

        verify(indicacaoService, never()).criarIndicacao(any());
    }

    @Test
    @WithMockUser(authorities = {"INDICACAO_VISUALIZAR", "ALOCACAO_CRIAR"})
    @DisplayName("CT-IND-05 · POST /api/v1/indicacoes sem INDICACAO_CRIAR (Gestão CTW) → 403 problem+json")
    void deveRetornar403QuandoUsuarioNaoPuderIndicar() throws Exception {
        mockMvc.perform(post(INDICACOES).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oportunidadeId\": 20, \"aprendizId\": 7}"))
                .andExpect(problemaJson(HttpStatus.FORBIDDEN));

        verify(indicacaoService, never()).criarIndicacao(any());
    }

    @Test
    @DisplayName("CT-IND-06 · POST /api/v1/indicacoes/lote válido → 201 com lista")
    void deveRetornar201QuandoIndicarEmLote() throws Exception {
        autenticarComo(Role.COORDENADOR);
        when(indicacaoService.criarIndicacoesEmLote(any())).thenReturn(List.of(indicacao(1L), indicacao(2L)));

        mockMvc.perform(comJson(post(INDICACOES + "/lote"), "{\"oportunidadeId\": 20, \"aprendizesIds\": [7, 8]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @DisplayName("CT-IND-07 · POST /api/v1/indicacoes/lote com lista vazia → 400")
    void deveRetornar400QuandoLoteEstiverVazio() throws Exception {
        autenticarComo(Role.COORDENADOR);

        mockMvc.perform(comJson(post(INDICACOES + "/lote"), "{\"oportunidadeId\": 20, \"aprendizesIds\": []}"))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail").value("A lista de IDs de aprendizes não pode estar vazia"));

        verify(indicacaoService, never()).criarIndicacoesEmLote(any());
    }

    @Test
    @DisplayName("CT-IND-08 · GET /api/v1/indicacoes/oportunidade/{oportunidadeId} → 200 (RF15-A1)")
    void deveRetornar200QuandoListarIndicacoesDaOportunidade() throws Exception {
        autenticarComo(Role.COORDENADOR);
        when(indicacaoService.buscarPorOportunidade(20L)).thenReturn(List.of(indicacao(1L)));

        mockMvc.perform(comToken(get(INDICACOES + "/oportunidade/{oportunidadeId}", 20L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].oportunidadeId").value(20));
    }

    @Test
    @DisplayName("CT-IND-09 · POST /api/v1/indicacoes/{id}/alocacao válido (Gestão CTW) → 201 (RF17-A1)")
    void deveRetornar201QuandoAlocarIndicacaoAprovada() throws Exception {
        autenticarComo(Role.GESTAO_CTW);
        when(indicacaoService.alocar(eq(5L), any())).thenReturn(alocacao(9L));

        mockMvc.perform(comJson(post(INDICACOES + "/{id}/alocacao", 5L), corpoAlocacao("\"Manutenção Elétrica\"", "\"2027-01-10\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ATIVA"))
                .andExpect(jsonPath("$.dataAlocacao").value("2027-01-10"));
    }

    @ParameterizedTest(name = "CT-IND-10 · POST /api/v1/indicacoes/5/alocacao com areaDestino = {0} → 400")
    @ValueSource(strings = {"null", "\"\"", "\"   \""})
    void deveRetornar400QuandoAreaDestinoForVazia(String area) throws Exception {
        autenticarComo(Role.GESTAO_CTW);

        mockMvc.perform(comJson(post(INDICACOES + "/{id}/alocacao", 5L), corpoAlocacao(area, "\"2027-01-10\"")))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));

        verify(indicacaoService, never()).alocar(any(), any());
    }

    @Test
    @DisplayName("CT-IND-11 · POST /api/v1/indicacoes/{id}/alocacao com data inexistente (2027-13-45) → 400")
    void deveRetornar400QuandoDataDeAlocacaoForInvalida() throws Exception {
        autenticarComo(Role.GESTAO_CTW);

        mockMvc.perform(comJson(post(INDICACOES + "/{id}/alocacao", 5L), corpoAlocacao("\"Manutenção\"", "\"2027-13-45\"")))
                .andExpect(status().isBadRequest());

        verify(indicacaoService, never()).alocar(any(), any());
    }

    @Test
    @DisplayName("CT-IND-12 · POST /api/v1/indicacoes/{id}/alocacao de indicação não aprovada → 422 (RF17-A1)")
    void deveRetornar422QuandoIndicacaoNaoEstiverAprovada() throws Exception {
        autenticarComo(Role.GESTAO_CTW);
        when(indicacaoService.alocar(eq(5L), any()))
                .thenThrow(new RegraDeNegocioException("Só é possível alocar aprendiz de indicação APROVADA."));

        mockMvc.perform(comJson(post(INDICACOES + "/{id}/alocacao", 5L), corpoAlocacao("\"Manutenção\"", "\"2027-01-10\"")))
                .andExpect(problemaJson(HttpStatus.UNPROCESSABLE_CONTENT))
                .andExpect(jsonPath("$.detail").value("Só é possível alocar aprendiz de indicação APROVADA."));
    }

    @Test
    @DisplayName("CT-IND-13 · POST /api/v1/indicacoes/{id}/alocacao por Coordenador (sem ALOCACAO_CRIAR) → 403")
    void deveRetornar403QuandoCoordenadorTentarAlocar() throws Exception {
        autenticarComo(Role.COORDENADOR);

        mockMvc.perform(comJson(post(INDICACOES + "/{id}/alocacao", 5L), corpoAlocacao("\"Manutenção\"", "\"2027-01-10\"")))
                .andExpect(problemaJson(HttpStatus.FORBIDDEN));

        verify(indicacaoService, never()).alocar(any(), any());
    }

    @Test
    @DisplayName("CT-IND-14 · GET /api/v1/indicacoes/dashboard?turmaId=1&unidade=UFN → 200 com métricas (RF18-A1/A3)")
    void deveRetornar200ComMetricasQuandoConsultarDashboard() throws Exception {
        autenticarComo(Role.GESTAO_CTW);
        DashboardResponseDTO dashboard = new DashboardResponseDTO(
                new MetricasGeraisDTO(10, 30.0, 3, 4, 3),
                List.of(new SituacaoAprendizDTO("Alocados", 3, 30.0),
                        new SituacaoAprendizDTO("Em Processo", 4, 40.0),
                        new SituacaoAprendizDTO("Sem Oportunidade", 3, 30.0)),
                List.of(),
                new OportunidadesResumoDTO(5, 10, 50.0));
        when(indicacaoService.obterDadosDashboard(1L, "UFN")).thenReturn(dashboard);

        mockMvc.perform(comToken(get(INDICACOES + "/dashboard").param("turmaId", "1").param("unidade", "UFN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metricasGerais.totalAprendizes").value(10))
                .andExpect(jsonPath("$.situacaoAprendizes.length()").value(3))
                .andExpect(jsonPath("$.oportunidadesEmAberto.vagasAbertas").value(5));
    }

    @Test
    @DisplayName("CT-IND-15 · GET /api/v1/indicacoes/dashboard?turmaId=abc → 400 problem+json")
    void deveRetornar400QuandoTurmaIdDoDashboardNaoForNumerico() throws Exception {
        autenticarComo(Role.GESTAO_CTW);

        mockMvc.perform(comToken(get(INDICACOES + "/dashboard").param("turmaId", "abc")))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));
    }

    @Test
    @WithMockUser(authorities = {"APRENDIZ_VISUALIZAR"})
    @DisplayName("CT-IND-16 · GET /api/v1/indicacoes/dashboard sem INDICACAO_VISUALIZAR → 403")
    void deveRetornar403QuandoUsuarioNaoPuderVerDashboard() throws Exception {
        mockMvc.perform(get(INDICACOES + "/dashboard"))
                .andExpect(problemaJson(HttpStatus.FORBIDDEN));
    }

    @Test
    @DisplayName("CT-IND-17 · POST /api/v1/indicacoes sem token → 401 problem+json")
    void deveRetornar401QuandoNaoHouverToken() throws Exception {
        mockMvc.perform(post(INDICACOES).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oportunidadeId\": 20, \"aprendizId\": 7}"))
                .andExpect(problemaJson(HttpStatus.UNAUTHORIZED));
    }

    @Test
    @DisplayName("CT-IND-18 · POST /api/v1/indicacoes com token adulterado → 401 problem+json")
    void deveRetornar401QuandoTokenForInvalido() throws Exception {
        when(jwtService.extrairUsuarioId("token-adulterado"))
                .thenThrow(new io.jsonwebtoken.security.SignatureException("assinatura inválida"));

        mockMvc.perform(post(INDICACOES).header("Authorization", "Bearer token-adulterado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oportunidadeId\": 20, \"aprendizId\": 7}"))
                .andExpect(problemaJson(HttpStatus.UNAUTHORIZED));

        verify(indicacaoService, never()).criarIndicacao(any());
    }
}
