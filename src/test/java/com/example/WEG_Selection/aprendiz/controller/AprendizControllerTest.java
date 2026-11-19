package com.example.WEG_Selection.aprendiz.controller;

import com.example.WEG_Selection.acesso.service.MatrizPermissoes;
import com.example.WEG_Selection.aprendiz.dto.AprendizResponseDTO;
import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import com.example.WEG_Selection.aprendiz.service.AprendizService;
import com.example.WEG_Selection.auth.service.JwtService;
import com.example.WEG_Selection.auth.service.TokenRevogacaoService;
import com.example.WEG_Selection.compartilhado.exception.ConflitoException;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.compartilhado.security.AcessoNegadoHandler;
import com.example.WEG_Selection.compartilhado.security.AutenticacaoEntryPoint;
import com.example.WEG_Selection.compartilhado.security.ProblemaJson;
import com.example.WEG_Selection.compartilhado.security.SecurityConfig;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa o contrato HTTP do cadastro manual de aprendiz (spec 001, RF03): rota em
 * {@code /api/v1}, campos obrigatórios, faixas de média e frequência, permissão
 * {@code APRENDIZ_EDITAR}, escopo ({@code 403}) e duplicidade ({@code 409}).
 *
 * <p>A cadeia de segurança real é exercitada; o serviço é dublê — as regras de negócio
 * estão em {@code AprendizServiceTest}.</p>
 */
@WebMvcTest(controllers = AprendizController.class)
@Import({
        SecurityConfig.class,
        MatrizPermissoes.class,
        ProblemaJson.class,
        AutenticacaoEntryPoint.class,
        AcessoNegadoHandler.class
})
class AprendizControllerTest {

    private static final String APRENDIZES = "/api/v1/aprendizes";
    private static final String TOKEN = "Bearer token-valido";
    private static final String CPF_MASCARADO = "•••.•••.•••-••";

    private static final String CORPO_MINIMO = """
            {"nomeCompleto": "Maria Silva Souza", "matricula": "20260001", "turmaId": 1}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private TokenRevogacaoService tokenRevogacaoService;

    @MockitoBean
    private AprendizService aprendizService;

    @BeforeEach
    void autenticaCoordenador() {
        when(jwtService.extrairUsuarioId("token-valido")).thenReturn(3L);
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(usuario(3L, Role.COORDENADOR)));
    }

    private Usuario usuario(Long id, Role role) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNome("Usuário de Teste");
        usuario.setRole(role);
        usuario.setAtivo(true);
        return usuario;
    }

    private void autenticaAutorDoProcesso() {
        when(jwtService.extrairUsuarioId("token-autor")).thenReturn(9L);
        when(usuarioRepository.findById(9L)).thenReturn(Optional.of(usuario(9L, Role.AUTOR_PROCESSO)));
    }

    private AprendizResponseDTO aprendizCriado() {
        return AprendizResponseDTO.builder()
                .id(10L)
                .nomeCompleto("Maria Silva Souza")
                .cpf(CPF_MASCARADO)
                .matricula("20260001")
                .turmaId(1L)
                .status(StatusAprendiz.ATIVO)
                .areasInteresse(Set.of())
                .notas(List.of())
                .build();
    }

    @Test
    void rf03_a1_cadastro_manual_com_campos_minimos_retorna_201() throws Exception {
        when(aprendizService.create(any(), any(Usuario.class))).thenReturn(aprendizCriado());

        mockMvc.perform(post(APRENDIZES)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_MINIMO))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, endsWith("/api/v1/aprendizes/10")))
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.matricula").value("20260001"))
                .andExpect(jsonPath("$.status").value("ATIVO"));

        verify(aprendizService).create(
                argThat(request -> request.nomeCompleto().equals("Maria Silva Souza")),
                argThat(usuario -> usuario.getId().equals(3L)));
    }

    @Test
    void rf03_a1_formulario_completo_com_status_retorna_201_e_cpf_mascarado() throws Exception {
        when(aprendizService.create(any(), any(Usuario.class))).thenReturn(aprendizCriado());

        mockMvc.perform(post(APRENDIZES)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomeCompleto": "Maria Silva Souza",
                                  "cpf": "123.456.789-09",
                                  "dataNascimento": "2008-05-20",
                                  "email": "maria.souza@example.com",
                                  "telefone": "47999990000",
                                  "endereco": "Rua Exemplo, 100",
                                  "matricula": "20260001",
                                  "turmaId": 1,
                                  "moduloAtual": "Módulo 3",
                                  "mediaGlobal": 8.25,
                                  "frequenciaPercentual": 92.5,
                                  "status": "ATIVO",
                                  "dataInicioCurso": "2025-02-01",
                                  "dataFimCurso": "2026-12-15",
                                  "areasInteresseIds": [1, 2]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cpf").value(CPF_MASCARADO));
    }

    @Test
    void rf03_a1_sem_nome_matricula_e_turma_retorna_400_problem_json() throws Exception {
        mockMvc.perform(post(APRENDIZES)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(containsString("O nome completo é obrigatório")))
                .andExpect(jsonPath("$.detail").value(containsString("A matrícula é obrigatória")))
                .andExpect(jsonPath("$.detail").value(containsString("A turma é obrigatória")));

        verify(aprendizService, never()).create(any(), any());
    }

    @Test
    void rf07_a3_media_acima_de_10_retorna_400() throws Exception {
        mockMvc.perform(post(APRENDIZES)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nomeCompleto": "Maria Silva Souza", "matricula": "20260001",
                                 "turmaId": 1, "mediaGlobal": 10.5}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("A média global deve estar entre 0 e 10"));

        verify(aprendizService, never()).create(any(), any());
    }

    @Test
    void rf07_a3_frequencia_acima_de_100_retorna_400() throws Exception {
        mockMvc.perform(post(APRENDIZES)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nomeCompleto": "Maria Silva Souza", "matricula": "20260001",
                                 "turmaId": 1, "frequenciaPercentual": 101}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("A frequência deve estar entre 0 e 100"));
    }

    @Test
    void rf03_a2_cpf_invalido_retorna_400_problem_json() throws Exception {
        when(aprendizService.create(any(), any(Usuario.class)))
                .thenThrow(new RequisicaoInvalidaException("CPF inválido: informe os 11 dígitos de um CPF válido."));

        mockMvc.perform(post(APRENDIZES)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_MINIMO))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void rf03_a2_duplicidade_retorna_409_problem_json() throws Exception {
        when(aprendizService.create(any(), any(Usuario.class)))
                .thenThrow(new ConflitoException("Já existe aprendiz cadastrado com a matrícula 20260001."));

        mockMvc.perform(post(APRENDIZES)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_MINIMO))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("Já existe aprendiz cadastrado com a matrícula 20260001."));
    }

    @Test
    void rf03_a4_turma_fora_do_escopo_retorna_403() throws Exception {
        when(aprendizService.create(any(), any(Usuario.class))).thenThrow(new ForaDoEscopoException());

        mockMvc.perform(post(APRENDIZES)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_MINIMO))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void rf03_a1_perfil_sem_aprendiz_editar_nao_cadastra_403() throws Exception {
        autenticaAutorDoProcesso();

        mockMvc.perform(post(APRENDIZES)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-autor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_MINIMO))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verify(aprendizService, never()).create(any(), any());
    }

    @Test
    void rf03_a1_perfil_sem_aprendiz_editar_nao_atualiza_403() throws Exception {
        autenticaAutorDoProcesso();

        mockMvc.perform(put(APRENDIZES + "/10")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-autor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_MINIMO))
                .andExpect(status().isForbidden());

        verify(aprendizService, never()).update(anyLong(), any());
    }

    @Test
    void rf03_a1_sem_token_retorna_401() throws Exception {
        mockMvc.perform(post(APRENDIZES)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_MINIMO))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
