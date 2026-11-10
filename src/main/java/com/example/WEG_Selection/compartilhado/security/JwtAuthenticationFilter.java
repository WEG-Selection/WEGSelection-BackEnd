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


public class JwtAuthenticationFilter extends OncePerRequestFilter {


    private static final Logger log =
            LoggerFactory.getLogger(JwtAuthenticationFilter.class);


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