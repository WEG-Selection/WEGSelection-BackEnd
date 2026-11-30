package com.example.WEG_Selection.auth.controller;

import com.example.WEG_Selection.acesso.service.MatrizPermissoes;
import com.example.WEG_Selection.auth.service.AuthService;
import com.example.WEG_Selection.auth.service.LimiteTentativasLogin;
import com.example.WEG_Selection.auth.service.RecuperacaoSenhaService;
import com.example.WEG_Selection.auth.service.TokenRevogacaoService;
import com.example.WEG_Selection.auth.service.JwtService;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.security.AcessoNegadoHandler;
import com.example.WEG_Selection.compartilhado.security.AutenticacaoEntryPoint;
import com.example.WEG_Selection.compartilhado.security.ProblemaJson;
import com.example.WEG_Selection.compartilhado.security.SecurityConfig;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa o endpoint {@code GET /api/v1/auth/me} ({@link AuthController}) com a cadeia de
 * segurança ativa: token válido devolve id, nome, perfil, permissões e escopo; sem token,
 * token adulterado/expirado e usuário inativo respondem {@code 401 problem+json} sem detalhe;
 * e a troca de perfil vale na chamada seguinte (spec 000, RF01-A3 e RF01-A6).
 *
 * <p>O {@link JwtAuthenticationFilter} e o {@link SecurityConfig} reais são exercitados; o
 * {@code JwtService} e o {@link UsuarioRepository} são dublês. Perfil e permissões vêm da
 * matriz real ({@link MatrizPermissoes}), relida do banco em cada chamada (constituição, regra 5).</p>
 */
@WebMvcTest(controllers = AuthController.class)
@Import({
        SecurityConfig.class,
        AuthService.class,
        LimiteTentativasLogin.class,
        MatrizPermissoes.class,
        ProblemaJson.class,
        AutenticacaoEntryPoint.class,
        AcessoNegadoHandler.class
})
class AuthMeControllerTest {

    private static final String ME = "/api/v1/auth/me";
    private static final String TOKEN_VALIDO = "Bearer token-valido";
    private static final String HASH = "hash-secreto";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private EscopoService escopoService;

    @MockitoBean
    private RecuperacaoSenhaService recuperacaoSenhaService;

    @MockitoBean
    private TokenRevogacaoService tokenRevogacaoService;

    private Usuario usuario(Role role, boolean ativo) {
        Unidade unidade = Unidade.builder().id(10L).nome("Unidade Teste").sigla("UT").build();
        Turma turma = Turma.builder().id(100L).codigo("T1").ano(2026).build();

        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("Maria Souza");
        usuario.setEmail("maria.souza@weg.net");
        usuario.setSenhaHash(HASH);
        usuario.setRole(role);
        usuario.setAtivo(ativo);
        usuario.setUnidade(unidade);
        usuario.setTurmas(new HashSet<>(Set.of(turma)));
        return usuario;
    }

    @BeforeEach
    void preparaEscopo() {
        // O escopo passa a ser montado pelo EscopoService (turmas coordenadas pelo usuário).
        when(escopoService.turmaIdsNoEscopo(any(Usuario.class))).thenReturn(List.of(100L));
    }

    @Test
    void rf01_a3_token_valido_retorna_id_nome_e_perfil() throws Exception {
        when(jwtService.extrairUsuarioId("token-valido")).thenReturn(1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario(Role.COORDENADOR, true)));
        MvcResult resultado = mockMvc.perform(get(ME).header(HttpHeaders.AUTHORIZATION, TOKEN_VALIDO))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nome").value("Maria Souza"))
                .andExpect(jsonPath("$.perfil").value("COORDENADOR"))
                .andExpect(jsonPath("$.permissoes", hasItem("APRENDIZ_VISUALIZAR")))
                .andExpect(jsonPath("$.escopo.unidadeId").value(10))
                .andExpect(jsonPath("$.escopo.turmaIds", hasItem(100)))
                .andReturn();

        String corpo = resultado.getResponse().getContentAsString();
        assertFalse(corpo.contains(HASH));
        assertFalse(corpo.contains("senha"));
        assertFalse(corpo.contains("token"));
    }

    @Test
    void rf01_a3_sem_token_retorna_401() throws Exception {
        mockMvc.perform(get(ME))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void rf01_a3_token_adulterado_ou_expirado_retorna_401() throws Exception {
        when(jwtService.extrairUsuarioId("token-adulterado"))
                .thenThrow(new JwtException("assinatura adulterada"));
        when(jwtService.extrairUsuarioId("token-expirado"))
                .thenThrow(new ExpiredJwtException(null, null, "expirado"));

        mockMvc.perform(get(ME).header(HttpHeaders.AUTHORIZATION, "Bearer token-adulterado"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(get(ME).header(HttpHeaders.AUTHORIZATION, "Bearer token-expirado"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void rf01_a6_usuario_inativo_retorna_401() throws Exception {
        when(jwtService.extrairUsuarioId("token-valido")).thenReturn(1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario(Role.COORDENADOR, false)));

        mockMvc.perform(get(ME).header(HttpHeaders.AUTHORIZATION, TOKEN_VALIDO))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void rf01_a6_troca_de_perfil_vale_na_proxima_chamada() throws Exception {
        AtomicReference<Usuario> atual = new AtomicReference<>(usuario(Role.COORDENADOR, true));
        when(jwtService.extrairUsuarioId("token-valido")).thenReturn(1L);
        when(usuarioRepository.findById(1L)).thenAnswer(invocacao -> Optional.of(atual.get()));

        mockMvc.perform(get(ME).header(HttpHeaders.AUTHORIZATION, TOKEN_VALIDO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("COORDENADOR"))
                .andExpect(jsonPath("$.permissoes", hasItem("TURMA_EDITAR")));

        atual.set(usuario(Role.GESTAO_CTW, true));

        mockMvc.perform(get(ME).header(HttpHeaders.AUTHORIZATION, TOKEN_VALIDO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("GESTAO_CTW"))
                .andExpect(jsonPath("$.permissoes", hasItem("ALOCACAO_CRIAR")))
                .andExpect(jsonPath("$.permissoes", not(hasItem("TURMA_EDITAR"))));
    }
}
