package com.example.WEG_Selection;

import com.example.WEG_Selection.compartilhado.NaoConformidade;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Conformidade das rotas com o contrato {@code specs/openapi.yaml}, cujo servidor base é
 * {@code /api/v1}. Uma rota do contrato que responde {@code 404} não foi implementada no
 * caminho combinado com o front-end (NC-09, NC-11).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Contrato OpenAPI · rotas em /api/v1")
class ContratoDeRotasIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(authorities = "INDICACAO_VISUALIZAR")
    @DisplayName("CT-API-01 · rota já migrada para /api/v1 responde (controle positivo)")
    void deveResponderRotaJaMigrada() throws Exception {
        mockMvc.perform(get("/api/v1/indicacoes/oportunidade/1"))
                .andExpect(status().isOk());
    }

    static Stream<Arguments> rotasDoContrato() {
        return Stream.of(
                Arguments.of(HttpMethod.GET, "/api/v1/usuarios"),
                Arguments.of(HttpMethod.GET, "/api/v1/unidades"),
                Arguments.of(HttpMethod.GET, "/api/v1/cursos"),
                Arguments.of(HttpMethod.GET, "/api/v1/disciplinas"),
                Arguments.of(HttpMethod.GET, "/api/v1/turnos"),
                Arguments.of(HttpMethod.GET, "/api/v1/turmas"),
                Arguments.of(HttpMethod.GET, "/api/v1/oportunidades"),
                Arguments.of(HttpMethod.GET, "/api/v1/entrevistas"),
                Arguments.of(HttpMethod.GET, "/api/v1/areas-interesse"),
                Arguments.of(HttpMethod.POST, "/api/v1/auth/logout"));
    }

    @ParameterizedTest(name = "CT-API-02 · [NC-09] {0} {1} existe no caminho do contrato (≠ 404)")
    @MethodSource("rotasDoContrato")
    @WithMockUser(authorities = {"USUARIO_GERENCIAR", "APRENDIZ_VISUALIZAR", "ACADEMICO_VISUALIZAR",
            "OPORTUNIDADE_VISUALIZAR", "ENTREVISTA_VISUALIZAR"})
    @NaoConformidade("NC-09")
    void deveExporRotaNoCaminhoDoContrato(HttpMethod metodo, String url) throws Exception {
        int statusObtido = mockMvc.perform(request(metodo, url)).andReturn().getResponse().getStatus();

        assertThat(statusObtido).as("%s %s", metodo, url).isNotEqualTo(404);
    }
}
