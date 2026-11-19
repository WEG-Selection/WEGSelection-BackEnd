package com.example.WEG_Selection.compartilhado.security;


import com.example.WEG_Selection.acesso.service.MatrizPermissoes;
import com.example.WEG_Selection.auth.service.JwtService;
import com.example.WEG_Selection.auth.service.TokenRevogacaoService;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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


/** Valida bearer JWTs, recusa os revogados e carrega o usuário e suas permissões atuais. */
public class JwtAuthenticationFilter extends OncePerRequestFilter {


    private static final Logger log =
            LoggerFactory.getLogger(JwtAuthenticationFilter.class);


    private static final String PREFIXO_BEARER = "Bearer ";


    private final JwtService jwtService;
    private final TokenRevogacaoService tokenRevogacaoService;
    private final UsuarioRepository usuarioRepository;
    private final MatrizPermissoes matrizPermissoes;
    private final AuthenticationEntryPoint entryPoint;


    /**
     * Cria o filtro com as portas de validação, revogação e consulta de usuário.
     * @param jwtService leitor e validador de JWT
     * @param tokenRevogacaoService consulta a lista de tokens revogados
     * @param usuarioRepository repositório para carregar o usuário ativo
     * @param matrizPermissoes matriz atual de permissões por perfil
     * @param entryPoint resposta padronizada de autenticação recusada
     */
    public JwtAuthenticationFilter(
            JwtService jwtService,
            TokenRevogacaoService tokenRevogacaoService,
            UsuarioRepository usuarioRepository,
            MatrizPermissoes matrizPermissoes,
            AuthenticationEntryPoint entryPoint) {


        this.jwtService = jwtService;
        this.tokenRevogacaoService = tokenRevogacaoService;
        this.usuarioRepository = usuarioRepository;
        this.matrizPermissoes = matrizPermissoes;
        this.entryPoint = entryPoint;
    }


    /**
     * Valida o bearer, rejeita tokens revogados e autentica a chamada com o usuário e as permissões atuais.
     * @param request requisição HTTP de entrada
     * @param response resposta HTTP a preencher se a autenticação falhar
     * @param filterChain próximo filtro da cadeia
     * @throws ServletException se um filtro subsequente falhar
     * @throws IOException se houver falha de entrada ou saída HTTP
     */
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {


        String uri = request.getRequestURI();


        String cabecalho = request.getHeader(HttpHeaders.AUTHORIZATION);


        if (cabecalho == null || !cabecalho.startsWith(PREFIXO_BEARER)) {
            log.warn("[JWT] Authorization ausente ou sem Bearer. Método: {} | URI: {}",
                    request.getMethod(), uri);


            filterChain.doFilter(request, response);
            return;
        }


        String token = cabecalho.substring(PREFIXO_BEARER.length()).trim();


        Long usuarioId;


        try {
            usuarioId = jwtService.extrairUsuarioId(token);

            if (tokenRevogacaoService.estaRevogado(token)) {
                log.warn("[JWT] Token revogado. URI: {}", uri);
                entryPoint.commence(request, response, null);
                return;
            }


            log.info("[JWT] Token válido. Usuário extraído: {} | URI: {}",
                    usuarioId, uri);


        } catch (JwtException | IllegalArgumentException e) {


            log.warn("[JWT] Token rejeitado. Motivo: {} | URI: {}",
                    e.getClass().getSimpleName(), uri);


            entryPoint.commence(request, response, null);
            return;
        }


        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);


        if (usuario == null) {
            log.warn("[JWT] Usuário {} não encontrado no banco. URI: {}",
                    usuarioId, uri);


            entryPoint.commence(request, response, null);
            return;
        }


        if (!Boolean.TRUE.equals(usuario.getAtivo())) {
            log.warn("[JWT] Usuário {} está inativo. URI: {}",
                    usuarioId, uri);


            entryPoint.commence(request, response, null);
            return;
        }


        Set<GrantedAuthority> authorities =
                matrizPermissoes.permissoesDe(usuario.getRole()).stream()
                        .map(permissao ->
                                (GrantedAuthority) new SimpleGrantedAuthority(permissao.name()))
                        .collect(Collectors.toSet());


        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        usuario, null, authorities);


        SecurityContext context =
                SecurityContextHolder.createEmptyContext();


        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);


        log.info("[JWT] Autenticação concluída. Usuário: {} | URI: {}",
                usuarioId, uri);


        filterChain.doFilter(request, response);
    }
}
