package com.example.WEG_Selection.conversa.controller;

import com.example.WEG_Selection.acesso.service.MatrizPermissoes;
import com.example.WEG_Selection.auth.service.JwtService;
import com.example.WEG_Selection.auth.service.TokenRevogacaoService;
import com.example.WEG_Selection.compartilhado.security.AcessoNegadoHandler;
import com.example.WEG_Selection.compartilhado.security.AutenticacaoEntryPoint;
import com.example.WEG_Selection.compartilhado.security.ProblemaJson;
import com.example.WEG_Selection.compartilhado.security.SecurityConfig;
import com.example.WEG_Selection.conversa.dto.CompetenciaResponseDTO;
import com.example.WEG_Selection.conversa.service.CompetenciaService;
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

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa o contrato HTTP do catálogo de competências (spec 002): {@code GET /api/v1/competencias}
 * devolve o catálogo fixo para usuário autenticado e recusa acesso anônimo.
 */
@WebMvcTest(controllers = CompetenciaController.class)
@Import({
        SecurityConfig.class,
        MatrizPermissoes.class,
        ProblemaJson.class,
        AutenticacaoEntryPoint.class,
        AcessoNegadoHandler.class
})
class CompetenciaControllerTest {

    private static final String COMPETENCIAS = "/api/v1/competencias";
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
    private CompetenciaService competenciaService;

    @BeforeEach
    void autenticaCoordenador() {
        Usuario usuario = new Usuario();
        usuario.setId(3L);
        usuario.setNome("Maria Souza");
        usuario.setRole(Role.COORDENADOR);
        usuario.setAtivo(true);

        when(jwtService.extrairUsuarioId("token-valido")).thenReturn(3L);
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(usuario));
    }

    @Test
    void rf05_a6_lista_catalogo_de_competencias_retorna_200() throws Exception {
        when(competenciaService.listarAtivas()).thenReturn(List.of(
                new CompetenciaResponseDTO(1L, "Comunicativo", List.of("comunicacao", "dialogo")),
                new CompetenciaResponseDTO(2L, "Organização", List.of("organizacao", "planejamento"))));

        mockMvc.perform(get(COMPETENCIAS).header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nome").value("Comunicativo"))
                .andExpect(jsonPath("$[0].sinonimos[0]").value("comunicacao"))
                .andExpect(jsonPath("$[1].nome").value("Organização"));
    }

    @Test
    void rf05_a6_catalogo_vazio_retorna_lista_vazia() throws Exception {
        when(competenciaService.listarAtivas()).thenReturn(List.of());

        mockMvc.perform(get(COMPETENCIAS).header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void rf05_a6_sem_token_retorna_401() throws Exception {
        mockMvc.perform(get(COMPETENCIAS))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
