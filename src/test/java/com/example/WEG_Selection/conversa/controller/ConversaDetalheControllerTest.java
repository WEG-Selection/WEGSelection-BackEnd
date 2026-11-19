package com.example.WEG_Selection.conversa.controller;

import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.conversa.dto.ConversaResponseDTO;
import com.example.WEG_Selection.conversa.service.ConversaService;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Rota de detalhe de uma conversa do aprendiz. A rota do contrato é
 * {@code /api/v1/aprendizes/{id}/conversas/{conversaId}} (NC-10, corrigida); o caminho
 * antigo, com {@code /conversas} repetido, segue respondendo até o front migrar.
 */
@WebMvcTest(ConversaController.class)
@Import(SegurancaApiTestConfig.class)
@DisplayName("Conversas · detalhe /api/v1/aprendizes/{id}/conversas/{conversaId}")
class ConversaDetalheControllerTest extends ApiWebMvcTestBase {

    @MockitoBean
    private ConversaService conversaService;

    @BeforeEach
    void autenticarCoordenador() {
        autenticarComo(Role.COORDENADOR);
        ConversaResponseDTO conversa = new ConversaResponseDTO(
                15L, 7L, new ConversaResponseDTO.Autor(1000L, "Coordenador Fictício"),
                OffsetDateTime.parse("2026-11-10T10:00:00-03:00"), "Acompanhamento",
                "Conteúdo fictício da conversa.", List.of(), OffsetDateTime.parse("2026-11-10T10:05:00-03:00"));
        when(conversaService.findById(any(Usuario.class), eq(7L), eq(15L))).thenReturn(conversa);
    }

    @Test
    @DisplayName("CT-CON-01 · GET /api/v1/aprendizes/{id}/conversas/{conversaId} → 200")
    void deveRetornar200QuandoDetalharConversaNaRotaDoContrato() throws Exception {
        mockMvc.perform(comToken(get("/api/v1/aprendizes/{id}/conversas/{conversaId}", 7L, 15L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(15))
                .andExpect(jsonPath("$.aprendizId").value(7));
    }

    @Test
    @DisplayName("CT-CON-02 · caminho antigo /conversas/{aprendizId}/conversas/{conversaId} continua respondendo (transição)")
    void caminhoAntigoContinuaRespondendo() throws Exception {
        mockMvc.perform(comToken(get("/api/v1/aprendizes/{id}/conversas/{aprendizId}/conversas/{conversaId}", 7L, 7L, 15L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(15));
    }
}
