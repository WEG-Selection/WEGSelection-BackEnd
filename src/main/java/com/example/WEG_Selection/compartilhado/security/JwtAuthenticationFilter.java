package com.example.WEG_Selection.compartilhado.security;

import com.example.WEG_Selection.acesso.service.MatrizPermissoes;
import com.example.WEG_Selection.auth.service.JwtService;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Filtro de autenticação JWT: lê o {@code Authorization: Bearer <token>}, valida com o
 * {@link JwtService} e, a cada requisição, recarrega o usuário do banco e as permissões do
 * seu perfil atual via {@link MatrizPermissoes} (RF01-A6).
 *
 * <p>O token carrega apenas o id do usuário; perfil e permissões nunca vêm do token, e sim
 * do estado atual no banco. Requisições sem token seguem anônimas (a rota pública de login
 * continua acessível); se o token for inválido/expirado, o usuário não existir ou estiver
 * inativo, responde {@code 401 application/problem+json} sem detalhe interno.</p>
 *
 * <p>Atende RF01-A6 (specs/000-login-perfis-e-permissoes).</p>
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIXO_BEARER = "Bearer ";

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;
    private final MatrizPermissoes matrizPermissoes;
    private final AuthenticationEntryPoint entryPoint;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UsuarioRepository usuarioRepository,
            MatrizPermissoes matrizPermissoes,
            AuthenticationEntryPoint entryPoint) {
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
        this.matrizPermissoes = matrizPermissoes;
        this.entryPoint = entryPoint;
    }

    /**
     * Autentica a requisição a partir do token Bearer, recarregando do banco o usuário e as
     * permissões do perfil atual, e segue a cadeia de filtros. Sem token, a requisição segue
     * anônima; token inválido, usuário inexistente ou inativo resultam em {@code 401}.
     *
     * @param request requisição HTTP corrente
     * @param response resposta HTTP corrente
     * @param filterChain cadeia de filtros a prosseguir
     * @throws ServletException em caso de falha no processamento do filtro
     * @throws IOException em caso de falha de I/O
     */
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String cabecalho = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecalho == null || !cabecalho.startsWith(PREFIXO_BEARER)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = cabecalho.substring(PREFIXO_BEARER.length()).trim();

        Long usuarioId;
        try {
            usuarioId = jwtService.extrairUsuarioId(token);
        } catch (JwtException | IllegalArgumentException e) {
            entryPoint.commence(request, response, null);
            return;
        }

        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null || !Boolean.TRUE.equals(usuario.getAtivo())) {
            entryPoint.commence(request, response, null);
            return;
        }

        Set<GrantedAuthority> authorities = matrizPermissoes.permissoesDe(usuario.getRole()).stream()
                .map(permissao -> (GrantedAuthority) new SimpleGrantedAuthority(permissao.name()))
                .collect(Collectors.toSet());

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(usuario, null, authorities);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        filterChain.doFilter(request, response);
    }
}
