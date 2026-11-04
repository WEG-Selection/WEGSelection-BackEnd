package com.example.WEG_Selection.compartilhado.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Trata acesso negado (usuário autenticado sem a permissão exigida) respondendo
 * {@code 403 application/problem+json}, com mensagem genérica e sem detalhe interno.
 *
 * <p>Atende RF01-A8 (specs/000-login-perfis-e-permissoes).</p>
 */
@Component
public class AcessoNegadoHandler implements AccessDeniedHandler {

    private static final String TITULO = "Acesso negado";
    private static final String DETALHE = "Você não tem permissão para acessar este recurso.";

    private final ProblemaJson problemaJson;

    public AcessoNegadoHandler(ProblemaJson problemaJson) {
        this.problemaJson = problemaJson;
    }

    /**
     * Responde {@code 403 application/problem+json} quando o usuário autenticado não possui
     * a permissão exigida pelo endpoint.
     *
     * @param request requisição que gerou o acesso negado
     * @param response resposta HTTP a ser preenchida
     * @param accessDeniedException exceção de autorização do Spring Security
     * @throws IOException em caso de falha ao escrever o corpo da resposta
     */
    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        problemaJson.escrever(response, HttpStatus.FORBIDDEN, TITULO, DETALHE);
    }
}
