package com.example.WEG_Selection.admin.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Rotas das correções do administrador (spec 009) e do desempenho da API (spec 010) com o H2
 * do perfil {@code test}: permissão, validação e formato da resposta.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Admin · correções e desempenho")
class AdminCorrecoesEObservabilidadeIntegrationTest {

    private static final String CORRIGIR = "/api/v1/admin/correcoes/entrevistas/999999/resultado";
    private static final String DESFAZER = "/api/v1/admin/correcoes/indicacoes/999999/desfazer";
    private static final String DESEMPENHO = "/api/v1/admin/dashboard/desempenho";

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(authorities = "RESULTADO_REGISTRAR")
    @DisplayName("RF23-A7: sem PROCESSO_CORRIGIR as correções respondem 403")
    void rf23_a7_sem_permissao_retorna_403() throws Exception {
        mockMvc.perform(post(CORRIGIR).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resultado\":\"PENDENTE\",\"motivo\":\"engano\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(DESFAZER).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"engano\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "PROCESSO_CORRIGIR")
    @DisplayName("RF23-A1: sem motivo → 400; entrevista inexistente → 404")
    void rf23_a1_valida_motivo_e_existencia() throws Exception {
        mockMvc.perform(post(CORRIGIR).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resultado\":\"PENDENTE\",\"motivo\":\" \"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(CORRIGIR).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resultado\":\"PENDENTE\",\"motivo\":\"engano\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(DESFAZER).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"engano\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "USUARIO_GERENCIAR")
    @DisplayName("RF24-A2: desempenho traz os totais, 60 minutos e a situação do banco")
    void rf24_a2_desempenho_responde_200() throws Exception {
        mockMvc.perform(get(DESEMPENHO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.porMinuto.length()").value(60))
                .andExpect(jsonPath("$.banco.disponivel").value(true))
                .andExpect(jsonPath("$.logins.sucesso").isNumber())
                .andExpect(jsonPath("$.rotasMaisLentas").isArray());
    }

    @Test
    @WithMockUser(authorities = "APRENDIZ_VISUALIZAR")
    @DisplayName("RF24-A4: sem USUARIO_GERENCIAR o desempenho responde 403")
    void rf24_a4_sem_permissao_retorna_403() throws Exception {
        mockMvc.perform(get(DESEMPENHO)).andExpect(status().isForbidden());
    }
}
