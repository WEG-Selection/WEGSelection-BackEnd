package com.example.WEG_Selection.compartilhado.security;

import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Escreve respostas de erro no formato {@code application/problem+json} (RFC 7807).
 *
 * <p>Concentra o formato dos erros de segurança para que {@code 401} e {@code 403} sejam
 * consistentes e nunca vazem detalhe interno (constituição, regra 4).</p>
 *
 * <p>Atende RF01-A2 e RF01-A8 (specs/000-login-perfis-e-permissoes).</p>
 */
@Component
public class ProblemaJson {

    private final ObjectMapper objectMapper;

    public ProblemaJson(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Serializa um {@link ProblemDetail} na resposta HTTP.
     *
     * @param response resposta a ser preenchida
     * @param status código HTTP
     * @param titulo título curto do problema
     * @param detalhe mensagem genérica, sem detalhe interno
     * @throws IOException em caso de falha ao escrever o corpo
     */
    public void escrever(HttpServletResponse response, HttpStatus status, String titulo, String detalhe)
            throws IOException {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(titulo);

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), problema);
    }
}
