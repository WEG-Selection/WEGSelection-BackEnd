package com.example.WEG_Selection.auth.controller;

import com.example.WEG_Selection.acesso.service.MatrizPermissoes;
import com.example.WEG_Selection.auth.service.AuthService;
import com.example.WEG_Selection.auth.service.LimiteTentativasLogin;
import com.example.WEG_Selection.auth.service.RecuperacaoSenhaService;
import com.example.WEG_Selection.auth.service.TokenRevogacaoService;
import com.example.WEG_Selection.auth.service.JwtService;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.Optional;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa o endpoint {@code POST /api/v1/auth/login} ({@link AuthController}) junto da regra real
 * do {@link AuthService}: sucesso, validação, os três motivos de falha com a mesma mensagem e a
 * ausência da senha na resposta (spec 000, RF01-A1, RF01-A2 e RF01-A5).
 *
 * <p>Os filtros de segurança ficam desligados aqui (a exposição pública do endpoint é testada no
 * {@code SecurityConfigTest}); o repositório e o JWT são dublês e o BCrypt é substituído por um
 * dublê para tornar os motivos de falha determinísticos.</p>
 */
@WebMvcTest(controllers = AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({AuthService.class, LimiteTentativasLogin.class, MatrizPermissoes.class})
class AuthControllerTest {

    private static final String EMAIL = "maria.souza@weg.net";
    private static final String SENHA = "Senha@123";
    private static final String HASH_GUARDADO = "hash-guardado";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private EscopoService escopoService;

    @MockitoBean
    private RecuperacaoSenhaService recuperacaoSenhaService;

    @MockitoBean
    private TokenRevogacaoService tokenRevogacaoService;

    private Usuario usuario(boolean ativo) {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("Maria Souza");
        usuario.setEmail(EMAIL);
        usuario.setMatricula("12345");
        usuario.setSenhaHash(HASH_GUARDADO);
        usuario.setRole(Role.COORDENADOR);
        usuario.setAtivo(ativo);
        return usuario;
    }

    private String credenciais() {
        return "{\"email\":\"" + EMAIL + "\",\"senha\":\"" + SENHA + "\"}";
    }

    @Test
    void rf01_a1_credenciais_validas_de_usuario_ativo_retornam_200_com_token_perfil_e_permissoes() throws Exception {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(true)));
        when(passwordEncoder.matches(SENHA, HASH_GUARDADO)).thenReturn(true);
        when(jwtService.gerarToken(1L)).thenReturn("token.jwt");
        when(jwtService.expiracaoEm()).thenReturn(Instant.parse("2026-10-16T19:30:00Z"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credenciais()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.token").value("token.jwt"))
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEm").value("2026-10-16T19:30:00Z"))
                .andExpect(jsonPath("$.usuario.id").value(1))
                .andExpect(jsonPath("$.usuario.perfil").value("COORDENADOR"))
                .andExpect(jsonPath("$.usuario.permissoes", hasItem("APRENDIZ_VISUALIZAR")));
    }

    @Test
    void rf01_a1_corpo_invalido_retorna_400_problem_json() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void rf01_a2_senha_errada_retorna_401_problem_json() throws Exception {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(true)));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + EMAIL + "\",\"senha\":\"senha-errada\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void rf01_a2_email_inexistente_retorna_401_problem_json() throws Exception {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credenciais()))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void rf01_a2_usuario_inativo_retorna_401_problem_json() throws Exception {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(false)));
        when(passwordEncoder.matches(SENHA, HASH_GUARDADO)).thenReturn(true);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credenciais()))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void rf01_a2_os_tres_motivos_tem_a_mesma_mensagem_no_endpoint() throws Exception {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(true)));
        String senhaErrada = corpoLogin("{\"email\":\"" + EMAIL + "\",\"senha\":\"senha-errada\"}");

        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());
        String emailInexistente = corpoLogin(credenciais());

        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(false)));
        when(passwordEncoder.matches(SENHA, HASH_GUARDADO)).thenReturn(true);
        String usuarioInativo = corpoLogin(credenciais());

        assertEquals(senhaErrada, emailInexistente);
        assertEquals(senhaErrada, usuarioInativo);
    }

    @Test
    void rf01_a5_senha_nao_aparece_na_resposta_http() throws Exception {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(true)));
        when(passwordEncoder.matches(SENHA, HASH_GUARDADO)).thenReturn(true);
        when(jwtService.gerarToken(1L)).thenReturn("token.jwt");
        when(jwtService.expiracaoEm()).thenReturn(Instant.parse("2026-10-16T19:30:00Z"));

        MvcResult resultado = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credenciais()))
                .andExpect(status().isOk())
                .andReturn();

        String corpo = resultado.getResponse().getContentAsString();
        assertFalse(corpo.contains(SENHA));
        assertFalse(corpo.contains(HASH_GUARDADO));
    }

    private String corpoLogin(String corpoRequisicao) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoRequisicao))
                .andExpect(status().isUnauthorized())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }
}
