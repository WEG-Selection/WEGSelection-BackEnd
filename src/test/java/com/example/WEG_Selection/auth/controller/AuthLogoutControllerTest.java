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
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa {@code POST /api/v1/auth/logout} ({@link AuthController}) com a cadeia de segurança
 * ativa: usuário autenticado recebe {@code 204} e o token é revogado; sem token ou com token
 * inválido recebe {@code 401 problem+json} (spec 000, RF01-A4).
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
class AuthLogoutControllerTest {

    private static final String LOGOUT = "/api/v1/auth/logout";
    private static final String TOKEN_VALIDO = "Bearer token-valido";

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

    private Usuario usuarioAtivo() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("Maria Souza");
        usuario.setEmail("maria.souza@weg.net");
        usuario.setSenhaHash("hash-secreto");
        usuario.setRole(Role.COORDENADOR);
        usuario.setAtivo(true);
        return usuario;
    }

    @Test
    void rf01_a4_logout_autenticado_retorna_204_sem_corpo() throws Exception {
        when(jwtService.extrairUsuarioId("token-valido")).thenReturn(1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioAtivo()));

        mockMvc.perform(post(LOGOUT).header(HttpHeaders.AUTHORIZATION, TOKEN_VALIDO))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        org.mockito.Mockito.verify(tokenRevogacaoService).revogar("token-valido");
    }

    @Test
    void rf01_a4_logout_nao_altera_o_usuario_no_banco() throws Exception {
        when(jwtService.extrairUsuarioId("token-valido")).thenReturn(1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioAtivo()));

        mockMvc.perform(post(LOGOUT).header(HttpHeaders.AUTHORIZATION, TOKEN_VALIDO))
                .andExpect(status().isNoContent());

        org.mockito.Mockito.verify(usuarioRepository, org.mockito.Mockito.never())
                .save(org.mockito.ArgumentMatchers.any(Usuario.class));
    }

    @Test
    void rf01_a4_logout_sem_token_retorna_401() throws Exception {
        mockMvc.perform(post(LOGOUT))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void rf01_a4_logout_com_token_invalido_retorna_401() throws Exception {
        when(jwtService.extrairUsuarioId("token-adulterado"))
                .thenThrow(new JwtException("assinatura adulterada"));

        mockMvc.perform(post(LOGOUT).header(HttpHeaders.AUTHORIZATION, "Bearer token-adulterado"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
