package com.example.WEG_Selection.entrevista.controller;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.entrevista.dto.EntrevistaResponseDTO;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.entrevista.service.EntrevistaService;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de {@code /entrevistas} (spec 005, RF16): agendamento, edição e registro
 * de resultado, com valores-limite de {@code localEntrevista} (255) e {@code resultado} (30).
 */
@WebMvcTest(EntrevistaController.class)
@Import(SegurancaApiTestConfig.class)
@DisplayName("Entrevistas · /api/v1/entrevistas")
class EntrevistaControllerTest extends ApiWebMvcTestBase {

    private static final String ENTREVISTAS = "/api/v1/entrevistas";

    @MockitoBean
    private EntrevistaService entrevistaService;

    @BeforeEach
    void autenticarAutorDoProcesso() {
        autenticarComo(Role.AUTOR_PROCESSO);
    }

    private static EntrevistaResponseDTO entrevista(long id) {
        return EntrevistaResponseDTO.builder()
                .id(id)
                .indicacaoId(3L)
                .dataHora(OffsetDateTime.parse("2026-12-01T14:00:00-03:00"))
                .localEntrevista("Sala Fictícia 2")
                .status(StatusEntrevista.AGENDADA)
                .build();
    }

    private static String corpoEntrevista(String indicacaoId, String local, String dataHora) {
        return """
                {"indicacaoId": %s, "dataHora": %s, "localEntrevista": %s,
                 "gestor": "Gestor Fictício", "observacao": "Levar documento", "status": "AGENDADA"}
                """.formatted(indicacaoId, dataHora, local);
    }

    private static String corpoValido() {
        return corpoEntrevista("3", "\"Sala Fictícia 2\"", "\"2026-12-01T14:00:00-03:00\"");
    }

    @Test
    @DisplayName("CT-ENT-01 · GET /api/v1/entrevistas → 200 com página JSON")
    void deveRetornar200QuandoListarEntrevistas() throws Exception {
        when(entrevistaService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(entrevista(1L)), PageRequest.of(0, 20), 1));

        mockMvc.perform(comToken(get(ENTREVISTAS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("AGENDADA"));
    }

    @Test
    @DisplayName("CT-ENT-02 · GET /api/v1/entrevistas/{id} existente → 200")
    void deveRetornar200QuandoEntrevistaExistir() throws Exception {
        when(entrevistaService.findById(1L)).thenReturn(entrevista(1L));

        mockMvc.perform(comToken(get(ENTREVISTAS + "/{id}", 1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.indicacaoId").value(3))
                .andExpect(jsonPath("$.localEntrevista").value("Sala Fictícia 2"));
    }

    @Test
    @DisplayName("CT-ENT-03 · GET /api/v1/entrevistas/{id} inexistente → 404 problem+json")
    void deveRetornar404QuandoEntrevistaNaoExistir() throws Exception {
        when(entrevistaService.findById(999L)).thenThrow(new RecursoNaoEncontradoException("Entrevista não encontrada"));

        mockMvc.perform(comToken(get(ENTREVISTAS + "/{id}", 999L)))
                .andExpect(problemaJson(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("CT-ENT-04 · POST /api/v1/entrevistas válido → 201 (RF16-A1)")
    void deveRetornar201QuandoEntrevistaForValida() throws Exception {
        when(entrevistaService.create(any())).thenReturn(entrevista(5L));

        mockMvc.perform(comJson(post(ENTREVISTAS), corpoValido()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    @DisplayName("RF16-A2 · rejeita status de entrevista fora do enum")
    void rf16_a2_rejeita_status_entrevista_fora_do_enum() throws Exception {
        String corpoComStatusInvalido = corpoValido().replace("AGENDADA", "INEXISTENTE");

        mockMvc.perform(comJson(post(ENTREVISTAS), corpoComStatusInvalido))
                .andExpect(status().isBadRequest());

        verify(entrevistaService, never()).create(any());
    }

    @Test
    @DisplayName("CT-ENT-05 · POST /api/v1/entrevistas sem indicacaoId → 400")
    void deveRetornar400QuandoIndicacaoForNula() throws Exception {
        mockMvc.perform(comJson(post(ENTREVISTAS), corpoEntrevista("null", "\"Sala\"", "\"2026-12-01T14:00:00-03:00\"")))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail").value("O ID da indicação é obrigatório"));

        verify(entrevistaService, never()).create(any());
    }

    @Test
    @DisplayName("CT-ENT-06 · POST /api/v1/entrevistas com local de 255 caracteres (limite) → 201")
    void deveAceitarLocalNoLimiteDe255Caracteres() throws Exception {
        when(entrevistaService.create(any())).thenReturn(entrevista(6L));

        mockMvc.perform(comJson(post(ENTREVISTAS), corpoEntrevista("3", "\"" + texto(255) + "\"", "\"2026-12-01T14:00:00-03:00\"")))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("CT-ENT-07 · POST /api/v1/entrevistas com local de 256 caracteres (limite + 1) → 400")
    void deveRetornar400QuandoLocalUltrapassar255Caracteres() throws Exception {
        mockMvc.perform(comJson(post(ENTREVISTAS), corpoEntrevista("3", "\"" + texto(256) + "\"", "\"2026-12-01T14:00:00-03:00\"")))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));

        verify(entrevistaService, never()).create(any());
    }

    @Test
    @DisplayName("CT-ENT-08 · POST /api/v1/entrevistas com dataHora em formato inválido → 400")
    void deveRetornar400QuandoDataHoraForInvalida() throws Exception {
        mockMvc.perform(comJson(post(ENTREVISTAS), corpoEntrevista("3", "\"Sala\"", "\"amanhã às 14h\"")))
                .andExpect(status().isBadRequest());

        verify(entrevistaService, never()).create(any());
    }

    @Test
    @DisplayName("CT-ENT-09 · PUT /api/v1/entrevistas/{id} válido → 200 (RF16-A2)")
    void deveRetornar200QuandoAtualizarEntrevista() throws Exception {
        when(entrevistaService.update(eq(1L), any())).thenReturn(entrevista(1L));

        mockMvc.perform(comJson(put(ENTREVISTAS + "/{id}", 1L), corpoValido()))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("CT-ENT-10 · POST /api/v1/entrevistas/{id}/resultado válido → 200 (RF16-A3)")
    void deveRetornar200QuandoRegistrarResultado() throws Exception {
        when(entrevistaService.registrarResultado(eq(1L), any())).thenReturn(entrevista(1L));

        mockMvc.perform(comJson(post(ENTREVISTAS + "/{id}/resultado", 1L), "{\"resultado\": \"APROVADO\", \"observacao\": \"ok\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("CT-ENT-11 · POST /api/v1/entrevistas/{id}/resultado com resultado vazio → 400")
    void deveRetornar400QuandoResultadoForVazio() throws Exception {
        mockMvc.perform(comJson(post(ENTREVISTAS + "/{id}/resultado", 1L), "{\"resultado\": \"\"}"))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail").value("O resultado é obrigatório"));

        verify(entrevistaService, never()).registrarResultado(any(), any());
    }

    @Test
    @DisplayName("CT-ENT-12 · POST /api/v1/entrevistas/{id}/resultado com 31 caracteres (limite 30 + 1) → 400")
    void deveRetornar400QuandoResultadoUltrapassar30Caracteres() throws Exception {
        mockMvc.perform(comJson(post(ENTREVISTAS + "/{id}/resultado", 1L), "{\"resultado\": \"" + texto(31) + "\"}"))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));
    }

    @Test
    @DisplayName("CT-ENT-13 · POST /api/v1/entrevistas/{id}/resultado em entrevista não realizada → 422 (RF16-A5)")
    void deveRetornar422QuandoEntrevistaNaoEstiverRealizada() throws Exception {
        when(entrevistaService.registrarResultado(eq(1L), any()))
                .thenThrow(new RegraDeNegocioException("Resultado só pode ser registrado em entrevista REALIZADA."));

        mockMvc.perform(comJson(post(ENTREVISTAS + "/{id}/resultado", 1L), "{\"resultado\": \"APROVADO\"}"))
                .andExpect(problemaJson(HttpStatus.UNPROCESSABLE_CONTENT))
                .andExpect(jsonPath("$.title").value("Regra de negócio violada"));
    }

    @Test
    @WithMockUser(authorities = {"ENTREVISTA_VISUALIZAR"})
    @DisplayName("CT-ENT-14 · [NC-03] POST /api/v1/entrevistas sem ENTREVISTA_CRIAR → 403")
    void deveRetornar403QuandoUsuarioNaoPuderAgendarEntrevista() throws Exception {
        when(entrevistaService.create(any())).thenReturn(entrevista(7L));

        mockMvc.perform(post(ENTREVISTAS).contentType(MediaType.APPLICATION_JSON).content(corpoValido()))
                .andExpect(problemaJson(HttpStatus.FORBIDDEN));
    }

    @Test
    @WithMockUser(authorities = {"ENTREVISTA_VISUALIZAR"})
    @DisplayName("CT-ENT-15 · [NC-03] POST /api/v1/entrevistas/{id}/resultado sem RESULTADO_REGISTRAR → 403 (RF16-A4)")
    void deveRetornar403QuandoUsuarioNaoPuderRegistrarResultado() throws Exception {
        when(entrevistaService.registrarResultado(eq(1L), any())).thenReturn(entrevista(1L));

        mockMvc.perform(post(ENTREVISTAS + "/{id}/resultado", 1L).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resultado\": \"APROVADO\"}"))
                .andExpect(problemaJson(HttpStatus.FORBIDDEN));
    }
}
