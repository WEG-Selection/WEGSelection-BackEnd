package com.example.WEG_Selection.compartilhado.security;

import com.example.WEG_Selection.acesso.model.enums.Permissao;
import com.example.WEG_Selection.acesso.service.MatrizPermissoes;
import com.example.WEG_Selection.auth.service.JwtService;
import com.example.WEG_Selection.auth.service.TokenRevogacaoService;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import tools.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testa o {@link JwtAuthenticationFilter}: token ausente, inválido, usuário inexistente/inativo
 * e o caminho feliz recarregando perfil e permissões do banco (spec 000, RF01-A6).
 *
 * <p>Teste de regra puro, com dublês, sem banco nem contexto Spring (constituição, regra 5).</p>
 */
@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private TokenRevogacaoService tokenRevogacaoService;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private MatrizPermissoes matrizPermissoes;

    @Mock
    private FilterChain filterChain;

    private JwtAuthenticationFilter filtro;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void preparar() {
        AutenticacaoEntryPoint entryPoint = new AutenticacaoEntryPoint(new ProblemaJson(new ObjectMapper()));
        filtro = new JwtAuthenticationFilter(
                jwtService, tokenRevogacaoService, usuarioRepository, matrizPermissoes, entryPoint);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    private Usuario usuario(Long id, Role role, boolean ativo) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNome("Fulano de Teste");
        usuario.setRole(role);
        usuario.setAtivo(ativo);
        return usuario;
    }

    @Test
    void rf01_a6_token_ausente_mantem_requisicao_anonima() throws Exception {
        filtro.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(200, response.getStatus());
    }

    @Test
    void rf01_a6_token_invalido_retorna_401_problem_json() throws Exception {
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-invalido");
        when(jwtService.extrairUsuarioId("token-invalido"))
                .thenThrow(new JwtException("assinatura adulterada"));

        filtro.doFilter(request, response, filterChain);

        verify(filterChain, never()).doFilter(any(), any());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(401, response.getStatus());
        assertTrue(response.getContentType().startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE));
        assertFalse(response.getContentAsString().contains("assinatura adulterada"));
    }

    @Test
    void rf01_a6_usuario_inexistente_retorna_401() throws Exception {
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-valido");
        when(jwtService.extrairUsuarioId("token-valido")).thenReturn(999L);
        when(usuarioRepository.findById(999L)).thenReturn(Optional.empty());

        filtro.doFilter(request, response, filterChain);

        verify(filterChain, never()).doFilter(any(), any());
        assertEquals(401, response.getStatus());
    }

    @Test
    void rf01_a6_usuario_inativo_retorna_401() throws Exception {
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-valido");
        when(jwtService.extrairUsuarioId("token-valido")).thenReturn(7L);
        when(usuarioRepository.findById(7L))
                .thenReturn(Optional.of(usuario(7L, Role.COORDENADOR, false)));

        filtro.doFilter(request, response, filterChain);

        verify(filterChain, never()).doFilter(any(), any());
        assertEquals(401, response.getStatus());
    }

    @Test
    void rf01_a6_token_valido_autentica_com_permissoes_do_perfil_atual() throws Exception {
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-valido");
        Usuario usuario = usuario(1L, Role.COORDENADOR, true);
        when(jwtService.extrairUsuarioId("token-valido")).thenReturn(1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(matrizPermissoes.permissoesDe(Role.COORDENADOR))
                .thenReturn(Set.of(Permissao.APRENDIZ_VISUALIZAR, Permissao.INDICACAO_CRIAR));

        filtro.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(autenticacao);
        assertEquals(usuario, autenticacao.getPrincipal());

        Set<String> autoridades = autenticacao.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        assertEquals(Set.of("APRENDIZ_VISUALIZAR", "INDICACAO_CRIAR"), autoridades);
    }

    @Test
    void rf01_a4_token_revogado_retorna_401_e_nao_carrega_usuario() throws Exception {
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-revogado");
        when(jwtService.extrairUsuarioId("token-revogado")).thenReturn(1L);
        when(tokenRevogacaoService.estaRevogado("token-revogado")).thenReturn(true);

        filtro.doFilter(request, response, filterChain);

        verify(filterChain, never()).doFilter(any(), any());
        verify(usuarioRepository, never()).findById(any());
        assertEquals(401, response.getStatus());
    }
}
