package com.example.WEG_Selection.unidade.controller;

import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.unidade.service.UnidadeService;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de {@code GET /api/v1/unidades} para um usuário autenticado.
 */
@WebMvcTest(UnidadeController.class)
@Import(SegurancaApiTestConfig.class)
@DisplayName("Unidades · /api/v1/unidades")
class UnidadeControllerTest extends ApiWebMvcTestBase {

    @MockitoBean
    private UnidadeService unidadeService;

    @BeforeEach
    void autenticarCoordenador() {
        autenticarComo(Role.COORDENADOR);
    }

    @Test
    @DisplayName("CT-UNI-01 · GET /api/v1/unidades autenticado → 200 com página JSON")
    void deveRetornar200ComPaginaQuandoListarUnidades() throws Exception {
        // Dado
        UnidadeResponseDTO unidade = UnidadeResponseDTO.builder()
                .id(1L)
                .nome("Unidade Fictícia Norte")
                .sigla("UFN")
                .ativo(true)
                .build();
        when(unidadeService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(unidade), PageRequest.of(0, 20), 1));

        // Quando / Então
        mockMvc.perform(comToken(get("/api/v1/unidades").param("page", "0").param("size", "20")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].nome").value("Unidade Fictícia Norte"))
                .andExpect(jsonPath("$.content[0].sigla").value("UFN"));
    }
}
