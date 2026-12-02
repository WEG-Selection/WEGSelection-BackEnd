package com.example.WEG_Selection.interesse.controller;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.interesse.dto.InteresseResponseDTO;
import com.example.WEG_Selection.interesse.service.InteresseService;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de {@code /interesse} (áreas de interesse, RF05-A7). O DTO declara
 * {@code @NotBlank} e {@code @Size}, mas o controller não usa {@code @Valid} (NC-07).
 */
@WebMvcTest(InteresseController.class)
@Import(SegurancaApiTestConfig.class)
@DisplayName("Áreas de interesse · /api/v1/areas-interesse")
class InteresseControllerTest extends ApiWebMvcTestBase {

    private static final String INTERESSE = "/api/v1/areas-interesse";

    @MockitoBean
    private InteresseService interesseService;

    @BeforeEach
    void autenticarAdministrador() {
        autenticarComo(Role.ADMINISTRADOR);
    }

    private static InteresseResponseDTO interesse(long id, String nome) {
        return InteresseResponseDTO.builder().id(id).nome(nome).descricao("Área fictícia").ativo(true).build();
    }

    @Test
    @DisplayName("CT-INT-01 · GET /api/v1/areas-interesse → 200 com lista JSON")
    void deveRetornar200QuandoListarInteresses() throws Exception {
        when(interesseService.listar()).thenReturn(List.of(interesse(1L, "Robótica")));

        mockMvc.perform(comToken(get(INTERESSE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Robótica"))
                .andExpect(jsonPath("$[0].ativo").value(true));
    }

    @Test
    @DisplayName("CT-INT-02 · GET /api/v1/areas-interesse/{id} existente → 200")
    void deveRetornar200QuandoInteresseExistir() throws Exception {
        when(interesseService.buscarPorId(1L)).thenReturn(interesse(1L, "Robótica"));

        mockMvc.perform(comToken(get(INTERESSE + "/{id}", 1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("CT-INT-03 · GET /api/v1/areas-interesse/{id} inexistente → 404 problem+json")
    void deveRetornar404QuandoInteresseNaoExistir() throws Exception {
        when(interesseService.buscarPorId(999L)).thenThrow(new RecursoNaoEncontradoException("Interesse não encontrado"));

        mockMvc.perform(comToken(get(INTERESSE + "/{id}", 999L)))
                .andExpect(problemaJson(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("CT-INT-04 · POST /api/v1/areas-interesse válido → 201")
    void deveRetornar201QuandoInteresseForValido() throws Exception {
        when(interesseService.criar(any())).thenReturn(interesse(2L, "Automação"));

        mockMvc.perform(comJson(post(INTERESSE), "{\"nome\": \"Automação\", \"descricao\": \"Área fictícia\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Automação"));
    }

    @Test
    @DisplayName("CT-INT-05 · PUT /api/v1/areas-interesse/{id} válido → 200")
    void deveRetornar200QuandoAtualizarInteresse() throws Exception {
        when(interesseService.atualizar(eq(1L), any())).thenReturn(interesse(1L, "Robótica Industrial"));

        mockMvc.perform(comJson(put(INTERESSE + "/{id}", 1L), "{\"nome\": \"Robótica Industrial\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Robótica Industrial"));
    }

    @Test
    @DisplayName("CT-INT-06 · DELETE /api/v1/areas-interesse/{id} → 204")
    void deveRetornar204QuandoExcluirInteresse() throws Exception {
        mockMvc.perform(comToken(delete(INTERESSE + "/{id}", 1L)))
                .andExpect(status().isNoContent());

        verify(interesseService).excluir(1L);
    }

    @Test
    @DisplayName("CT-INT-07 · [NC-07] POST /api/v1/areas-interesse com nome nulo → 400 (falta @Valid no controller)")
    void deveRetornar400QuandoNomeForNulo() throws Exception {
        when(interesseService.criar(any())).thenReturn(interesse(3L, null));

        mockMvc.perform(comJson(post(INTERESSE), "{\"nome\": null, \"descricao\": \"Sem nome\"}"))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));

        verify(interesseService, never()).criar(any());
    }

    @Test
    @DisplayName("CT-INT-08 · [NC-07] PUT /api/v1/areas-interesse/{id} com nome de 121 caracteres (limite 120 + 1) → 400")
    void deveRetornar400QuandoNomeUltrapassar120Caracteres() throws Exception {
        when(interesseService.atualizar(eq(1L), any())).thenReturn(interesse(1L, texto(121)));

        mockMvc.perform(comJson(put(INTERESSE + "/{id}", 1L), "{\"nome\": \"" + texto(121) + "\"}"))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));
    }

    @Test
    @DisplayName("CT-INT-09 · GET /api/v1/areas-interesse sem token → 401 problem+json")
    void deveRetornar401QuandoNaoHouverToken() throws Exception {
        mockMvc.perform(get(INTERESSE))
                .andExpect(problemaJson(HttpStatus.UNAUTHORIZED));
    }
}
