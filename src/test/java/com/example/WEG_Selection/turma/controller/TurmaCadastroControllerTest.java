package com.example.WEG_Selection.turma.controller;

import com.example.WEG_Selection.compartilhado.exception.ConflitoException;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.turma.dto.TurmaResumo;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.turma.service.TurmaService;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP do cadastro manual de turma ({@code POST /api/v1/turmas}): campos
 * obrigatórios, faixa do ano, URL da planilha só {@code https}, permissão
 * {@code TURMA_EDITAR}, cabeçalho {@code Location} e tradução dos erros do serviço
 * ({@code 403}, {@code 409}, {@code 422}). A cadeia de segurança é a real; o serviço é
 * dublê — as regras estão em {@code TurmaServiceCadastroTest}.
 */
@WebMvcTest(TurmaController.class)
@Import(SegurancaApiTestConfig.class)
@DisplayName("Turmas · POST /api/v1/turmas")
class TurmaCadastroControllerTest extends ApiWebMvcTestBase {

    private static final String TURMAS = "/api/v1/turmas";
    private static final String CORPO_MINIMO = """
            {"codigo": "MI-80", "ano": 2026, "cursoId": 1, "unidadeId": 2}
            """;

    @MockitoBean
    private TurmaService turmaService;

    @BeforeEach
    void autenticarCoordenador() {
        autenticarComo(Role.COORDENADOR);
    }

    private static TurmaResumo turmaCriada() {
        return TurmaResumo.builder()
                .id(7L)
                .codigo("MI-80")
                .ano(2026)
                .status(Status.PLANEJADA)
                .build();
    }

    @Test
    @DisplayName("CT-TUR-04 · POST /api/v1/turmas com campos mínimos → 201 com Location")
    void rf04_a5_cadastro_com_campos_minimos_retorna_201_com_location() throws Exception {
        // Dado
        when(turmaService.create(any(Usuario.class), any())).thenReturn(turmaCriada());

        // Quando / Então
        mockMvc.perform(comJson(post(TURMAS), CORPO_MINIMO))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, endsWith("/api/v1/turmas/7")))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.status").value("PLANEJADA"));

        verify(turmaService).create(
                argThat(usuario -> usuario.getRole() == Role.COORDENADOR),
                argThat(request -> request.codigo().equals("MI-80") && request.cursoId().equals(1L)));
    }

    @Test
    @DisplayName("CT-TUR-05 · formulário completo (turno, status, planilha, responsáveis) → 201")
    void rf04_a6_formulario_completo_retorna_201() throws Exception {
        // Dado
        when(turmaService.create(any(Usuario.class), any())).thenReturn(turmaCriada());

        // Quando / Então
        mockMvc.perform(comJson(post(TURMAS), """
                        {
                          "codigo": "MI-80",
                          "ano": 2026,
                          "cursoId": 1,
                          "unidadeId": 2,
                          "dataInicio": "2026-02-01",
                          "dataFim": "2027-12-15",
                          "turno": "PRIMEIRO_TURNO",
                          "status": "ATIVA",
                          "urlPlanilha": "https://planilhas.example.com/turma-mi-80.xlsx",
                          "coordenadorId": 1000,
                          "gestorId": 1002
                        }
                        """))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("CT-TUR-06 · sem código, ano, curso e unidade → 400 problem+json")
    void rf04_a5_sem_campos_obrigatorios_retorna_400() throws Exception {
        // Quando / Então
        mockMvc.perform(comJson(post(TURMAS), "{}"))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail").value(containsString("O código da turma é obrigatório")))
                .andExpect(jsonPath("$.detail").value(containsString("O ano da turma é obrigatório")))
                .andExpect(jsonPath("$.detail").value(containsString("O curso é obrigatório")))
                .andExpect(jsonPath("$.detail").value(containsString("A unidade é obrigatória")));

        verify(turmaService, never()).create(any(), any());
    }

    @Test
    @DisplayName("CT-TUR-07 · ano fora de 2000–2100 → 400")
    void rf04_a5_ano_fora_da_faixa_retorna_400() throws Exception {
        // Quando / Então
        mockMvc.perform(comJson(post(TURMAS), """
                        {"codigo": "MI-80", "ano": 1999, "cursoId": 1, "unidadeId": 2}
                        """))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail").value("O ano da turma deve estar entre 2000 e 2100"));
    }

    @Test
    @DisplayName("CT-TUR-08 · URL da planilha fora de https (ex.: file://) → 400")
    void rf04_a5_url_da_planilha_sem_https_retorna_400() throws Exception {
        // Quando / Então
        mockMvc.perform(comJson(post(TURMAS), """
                        {"codigo": "MI-80", "ano": 2026, "cursoId": 1, "unidadeId": 2,
                         "urlPlanilha": "file:///etc/passwd"}
                        """))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail").value("A URL da planilha deve começar com https://"));

        verify(turmaService, never()).create(any(), any());
    }

    @Test
    @DisplayName("CT-TUR-09 · código já cadastrado → 409 problem+json")
    void rf04_a5_codigo_duplicado_retorna_409() throws Exception {
        // Dado
        when(turmaService.create(any(Usuario.class), any()))
                .thenThrow(new ConflitoException("Já existe turma cadastrada com o código MI-80."));

        // Quando / Então
        mockMvc.perform(comJson(post(TURMAS), CORPO_MINIMO))
                .andExpect(problemaJson(HttpStatus.CONFLICT))
                .andExpect(jsonPath("$.detail").value("Já existe turma cadastrada com o código MI-80."));
    }

    @Test
    @DisplayName("CT-TUR-10 · responsável com perfil errado ou inativo → 422 problem+json")
    void rf04_a6_responsavel_invalido_retorna_422() throws Exception {
        // Dado
        when(turmaService.create(any(Usuario.class), any()))
                .thenThrow(new RegraDeNegocioException(
                        "O gestor da turma precisa ser um usuário ativo com perfil GESTAO_CTW."));

        // Quando / Então
        mockMvc.perform(comJson(post(TURMAS), CORPO_MINIMO))
                .andExpect(problemaJson(HttpStatus.UNPROCESSABLE_CONTENT));
    }

    @Test
    @DisplayName("CT-TUR-11 · coordenador cadastrando turma de outro coordenador → 403")
    void rf04_a8_turma_de_outro_coordenador_retorna_403() throws Exception {
        // Dado
        when(turmaService.create(any(Usuario.class), any())).thenThrow(new ForaDoEscopoException());

        // Quando / Então
        mockMvc.perform(comJson(post(TURMAS), CORPO_MINIMO))
                .andExpect(problemaJson(HttpStatus.FORBIDDEN));
    }

    @Test
    @DisplayName("CT-TUR-12 · perfil sem TURMA_EDITAR não cadastra → 403")
    void rf04_a5_perfil_sem_turma_editar_nao_cadastra() throws Exception {
        // Dado
        autenticarComo(Role.AUTOR_PROCESSO);

        // Quando / Então
        mockMvc.perform(comJson(post(TURMAS), CORPO_MINIMO))
                .andExpect(problemaJson(HttpStatus.FORBIDDEN));

        verify(turmaService, never()).create(any(), any());
    }

    @Test
    @DisplayName("CT-TUR-13 · perfil sem TURMA_EDITAR não edita (PATCH) → 403")
    void rf04_a5_perfil_sem_turma_editar_nao_edita() throws Exception {
        // Dado
        autenticarComo(Role.GESTAO_CTW);

        // Quando / Então
        mockMvc.perform(comJson(patch(TURMAS + "/1"), "{}"))
                .andExpect(problemaJson(HttpStatus.FORBIDDEN));

        verify(turmaService, never()).partialUpdate(any(), anyLong(), any());
    }

    @Test
    @DisplayName("CT-TUR-14 · POST /api/v1/turmas sem token → 401")
    void rf04_a5_sem_token_retorna_401() throws Exception {
        // Quando / Então
        mockMvc.perform(post(TURMAS).contentType(MediaType.APPLICATION_JSON).content(CORPO_MINIMO))
                .andExpect(problemaJson(HttpStatus.UNAUTHORIZED));
    }
}
