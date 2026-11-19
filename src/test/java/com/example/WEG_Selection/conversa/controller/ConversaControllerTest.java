package com.example.WEG_Selection.conversa.controller;

import com.example.WEG_Selection.acesso.service.MatrizPermissoes;
import com.example.WEG_Selection.auth.service.JwtService;
import com.example.WEG_Selection.auth.service.TokenRevogacaoService;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.compartilhado.security.AcessoNegadoHandler;
import com.example.WEG_Selection.compartilhado.security.AutenticacaoEntryPoint;
import com.example.WEG_Selection.compartilhado.security.ProblemaJson;
import com.example.WEG_Selection.compartilhado.security.SecurityConfig;
import com.example.WEG_Selection.conversa.dto.CompetenciaResponseDTO;
import com.example.WEG_Selection.conversa.dto.ConversaResponseDTO;
import com.example.WEG_Selection.conversa.service.ConversaService;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa o contrato HTTP das conversas (spec 002): registro com o autor logado,
 * recusa de competência fora do catálogo ou inativa, imutabilidade, escopo
 * ({@code 403}), validação do conteúdo, listagem paginada e ausência de histórico.
 *
 * <p>A cadeia de segurança real é exercitada: o acesso é por <em>código</em> de
 * permissão, nunca por nome de perfil (constituição, regra 3). O serviço é dublê —
 * as regras de negócio estão em {@code ConversaServiceTest}.</p>
 */
@WebMvcTest(controllers = ConversaController.class)
@Import({
        SecurityConfig.class,
        MatrizPermissoes.class,
        ProblemaJson.class,
        AutenticacaoEntryPoint.class,
        AcessoNegadoHandler.class
})
class ConversaControllerTest {

    private static final String CONVERSAS = "/api/v1/aprendizes/7/conversas";
    private static final String TOKEN = "Bearer token-valido";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private TokenRevogacaoService tokenRevogacaoService;

    @MockitoBean
    private ConversaService conversaService;

    @BeforeEach
    void autenticaCoordenador() {
        when(jwtService.extrairUsuarioId("token-valido")).thenReturn(3L);
        when(usuarioRepository.findById(3L)).thenReturn(java.util.Optional.of(usuario(Role.COORDENADOR)));
    }

    private Usuario usuario(Role role) {
        Usuario usuario = new Usuario();
        usuario.setId(3L);
        usuario.setNome("Maria Souza");
        usuario.setRole(role);
        usuario.setAtivo(true);
        return usuario;
    }

    private ConversaResponseDTO conversa() {
        return new ConversaResponseDTO(
                10L,
                7L,
                new ConversaResponseDTO.Autor(3L, "Maria Souza"),
                OffsetDateTime.parse("2026-02-18T14:30:00Z"),
                "Acompanhamento da semana",
                "Apresentou boa comunicação no feedback do grupo.",
                List.of(new CompetenciaResponseDTO(1L, "Comunicativo", List.of("comunicacao", "dialogo"))),
                OffsetDateTime.parse("2026-02-18T14:30:00Z"));
    }

    @Test
    void rf05_a1_registra_conversa_retorna_201_com_o_autor_logado() throws Exception {
        when(conversaService.registrar(eq(7L), any(), any(Usuario.class))).thenReturn(conversa());

        mockMvc.perform(post(CONVERSAS)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assunto": "Acompanhamento da semana",
                                  "conteudo": "Apresentou boa comunicação no feedback do grupo.",
                                  "competencias": [1]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.aprendizId").value(7))
                .andExpect(jsonPath("$.autor.id").value(3))
                .andExpect(jsonPath("$.autor.nome").value("Maria Souza"))
                .andExpect(jsonPath("$.conteudo").value("Apresentou boa comunicação no feedback do grupo."))
                .andExpect(jsonPath("$.competencias[0].nome").value("Comunicativo"))
                .andExpect(jsonPath("$.dataConversa").exists())
                .andExpect(jsonPath("$.criadoEm").exists());
    }

    @Test
    void rf05_a2_competencia_fora_do_catalogo_retorna_400() throws Exception {
        when(conversaService.registrar(eq(7L), any(), any(Usuario.class)))
                .thenThrow(new RequisicaoInvalidaException(
                        "Uma ou mais competências informadas não existem ou estão inativas no catálogo."));

        mockMvc.perform(post(CONVERSAS)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "conteudo": "Conteúdo da conversa",
                                  "competencias": [99]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rf05_a8_competencia_inativa_retorna_400() throws Exception {
        when(conversaService.registrar(eq(7L), any(), any(Usuario.class)))
                .thenThrow(new RequisicaoInvalidaException(
                        "Uma ou mais competências informadas não existem ou estão inativas no catálogo."));

        mockMvc.perform(post(CONVERSAS)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "conteudo": "Conteúdo da conversa",
                                  "competencias": [2]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void rf05_a3_conversa_e_imutavel_nao_ha_edicao_nem_exclusao() throws Exception {
        mockMvc.perform(put(CONVERSAS)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"conteudo": "Conteúdo alterado"}
                                """))
                .andExpect(status().isMethodNotAllowed());

        mockMvc.perform(delete(CONVERSAS).header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void rf05_a4_fora_do_escopo_retorna_403() throws Exception {
        when(conversaService.listar(eq(7L), any(), any(), any(), eq(0), eq(20), any(Usuario.class)))
                .thenThrow(new ForaDoEscopoException());

        mockMvc.perform(get(CONVERSAS).header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void rf05_a5_conteudo_vazio_retorna_400() throws Exception {
        mockMvc.perform(post(CONVERSAS)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assunto": "Sem conteúdo", "conteudo": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("O conteúdo da conversa é obrigatório"));

        verify(conversaService, never()).registrar(eq(7L), any(), any());
    }

    @Test
    void rf05_a5_conteudo_acima_de_5000_caracteres_retorna_400() throws Exception {
        String conteudoLongo = "a".repeat(5001);

        mockMvc.perform(post(CONVERSAS)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"conteudo\": \"" + conteudoLongo + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("O conteúdo da conversa deve ter no máximo 5000 caracteres"));
    }

    @Test
    void rf06_a1_lista_conversas_retorna_200_paginado() throws Exception {
        when(conversaService.listar(eq(7L), any(), any(), any(), eq(0), eq(20), any(Usuario.class)))
                .thenReturn(new PageImpl<>(List.of(conversa())));

        mockMvc.perform(get(CONVERSAS).header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content[0].id").value(10))
                .andExpect(jsonPath("$.content[0].autor.nome").value("Maria Souza"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void rf06_a1_filtros_de_periodo_e_competencia_sao_recebidos() throws Exception {
        when(conversaService.listar(eq(7L), any(), any(), any(), eq(0), eq(20), any(Usuario.class)))
                .thenReturn(Page.empty());

        mockMvc.perform(get(CONVERSAS)
                        .header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .param("de", "2026-02-01")
                        .param("ate", "2026-02-28")
                        .param("competenciaId", "1"))
                .andExpect(status().isOk());

        verify(conversaService).listar(eq(7L), eq("2026-02-01"), eq("2026-02-28"), eq(1L), eq(0), eq(20), any(Usuario.class));
    }

    @Test
    void rf06_a2_sem_historico_retorna_lista_vazia() throws Exception {
        when(conversaService.listar(eq(7L), any(), any(), any(), eq(0), eq(20), any(Usuario.class)))
                .thenReturn(Page.empty());

        mockMvc.perform(get(CONVERSAS).header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void rf06_a3_sem_permissao_retorna_403() throws Exception {
        when(jwtService.extrairUsuarioId("token-autor")).thenReturn(9L);
        when(usuarioRepository.findById(9L)).thenReturn(java.util.Optional.of(usuarioSemConversa()));

        mockMvc.perform(get(CONVERSAS).header(HttpHeaders.AUTHORIZATION, "Bearer token-autor"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verify(conversaService, never()).listar(any(), any(), any(), any(), anyInt(), anyInt(), any());
    }

    @Test
    void rf05_a1_sem_token_retorna_401() throws Exception {
        mockMvc.perform(get(CONVERSAS))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    private Usuario usuarioSemConversa() {
        Usuario usuario = new Usuario();
        usuario.setId(9L);
        usuario.setNome("João Autor");
        usuario.setRole(Role.AUTOR_PROCESSO);
        usuario.setAtivo(true);
        return usuario;
    }
}
