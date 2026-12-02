package com.example.WEG_Selection.compartilhado.security;

import com.example.WEG_Selection.acesso.service.MatrizPermissoes;
import com.example.WEG_Selection.auth.controller.AuthController;
import com.example.WEG_Selection.auth.dto.LoginResponse;
import com.example.WEG_Selection.auth.service.AuthService;
import com.example.WEG_Selection.auth.service.RecuperacaoSenhaService;
import com.example.WEG_Selection.auth.service.TokenRevogacaoService;
import com.example.WEG_Selection.auth.service.JwtService;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa as regras do {@link SecurityConfig}: login e documentação públicos, todo o restante
 * autenticado, com {@code 401 application/problem+json} para requisição sem token
 * (spec 000, RF01-A1, RF01-A6 e RF01-A8).
 *
 * <p>Usa o {@link ControladorDeTeste} para a rota protegida e o {@link AuthController} real
 * (com o {@link AuthService} dublê) para a rota pública de login.</p>
 */
@WebMvcTest(controllers = {ControladorDeTeste.class, AuthController.class})
@Import({SecurityConfig.class, ProblemaJson.class, AutenticacaoEntryPoint.class, AcessoNegadoHandler.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private MatrizPermissoes matrizPermissoes;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private RecuperacaoSenhaService recuperacaoSenhaService;

    @MockitoBean
    private TokenRevogacaoService tokenRevogacaoService;

    private Usuario usuarioAtivo() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("Fulano de Teste");
        usuario.setRole(Role.COORDENADOR);
        usuario.setAtivo(true);
        return usuario;
    }

    private LoginResponse loginResponse() {
        return LoginResponse.builder()
                .token("token")
                .tipo("Bearer")
                .expiraEm(Instant.parse("2026-10-16T19:30:00Z"))
                .usuario(new LoginResponse.UsuarioAutenticado(1L, "Fulano de Teste", Role.COORDENADOR, List.of()))
                .build();
    }

    @Test
    void rf01_a1_login_post_e_publico() throws Exception {
        when(authService.autenticar(any())).thenReturn(loginResponse());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"fulano@weg.net\",\"senha\":\"Senha@123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void rf01_a6_rota_protegida_sem_token_retorna_401_problem_json() throws Exception {
        mockMvc.perform(get("/api/v1/protegida"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test
    void rf01_a1_login_so_e_publico_no_post() throws Exception {
        mockMvc.perform(get("/api/v1/auth/login"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rf01_a1_documentacao_nao_exige_autenticacao() throws Exception {
        MvcResult resultado = mockMvc.perform(get("/v3/api-docs")).andReturn();

        assertNotEquals(401, resultado.getResponse().getStatus());
    }

    @Test
    void rf01_a6_rota_protegida_com_token_valido_autentica() throws Exception {
        when(jwtService.extrairUsuarioId("token-valido")).thenReturn(1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioAtivo()));
        when(matrizPermissoes.permissoesDe(Role.COORDENADOR)).thenReturn(Set.of());

        mockMvc.perform(get("/api/v1/protegida")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-valido"))
                .andExpect(status().isOk());
    }
}
