package com.example.WEG_Selection.compartilhado.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Ponto de entrada de autenticação que responde {@code 401 application/problem+json}, com
 * mensagem genérica e sem vazar detalhe interno.
 *
 * <p>Usado quando falta token em rota protegida e, também, pelo
 * {@link JwtAuthenticationFilter} quando o token é inválido ou o usuário é inativo/inexistente
 * (RF01-A2, RF01-A6).</p>
 *
 * <p>Atende RF01-A2 e RF01-A6 (specs/000-login-perfis-e-permissoes).</p>
 */
@Component
public class AutenticacaoEntryPoint implements AuthenticationEntryPoint {

    private static final String TITULO = "Não autenticado";
    private static final String DETALHE = "Autenticação necessária ou credenciais inválidas.";

    private final ProblemaJson problemaJson;

    public AutenticacaoEntryPoint(ProblemaJson problemaJson) {
        this.problemaJson = problemaJson;
    }

    /**
     * Responde {@code 401 application/problem+json} quando a autenticação é necessária e
     * está ausente, inválida ou expirada.
     *
     * @param request requisição que exigiu autenticação
     * @param response resposta HTTP a ser preenchida
     * @param authException exceção de autenticação do Spring Security
     * @throws IOException em caso de falha ao escrever o corpo da resposta
     */
    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException) throws IOException {
        problemaJson.escrever(response, HttpStatus.UNAUTHORIZED, TITULO, DETALHE);
    }
}
