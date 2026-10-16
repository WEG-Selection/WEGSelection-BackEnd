package com.example.WEG_Selection.compartilhado.security;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.InsufficientAuthenticationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testa o {@link AutenticacaoEntryPoint}: falta de autenticação em rota protegida responde
 * {@code 401 application/problem+json} com mensagem genérica e sem detalhe interno
 * (spec 000, RF01-A2 e RF01-A6).
 *
 * <p>Teste de regra puro, sem banco nem contexto Spring (constituição, regra 5).</p>
 */
class AutenticacaoEntryPointTest {

    @Test
    void rf01_a2_resposta_401_problem_json_sem_detalhe_interno() throws Exception {
        AutenticacaoEntryPoint entryPoint = new AutenticacaoEntryPoint(new ProblemaJson(new ObjectMapper()));
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        entryPoint.commence(
                request,
                response,
                new InsufficientAuthenticationException("detalhe interno secreto"));

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentType().startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE));

        String corpo = response.getContentAsString();
        assertTrue(corpo.contains("401"));
        assertFalse(corpo.contains("detalhe interno secreto"));
    }
}
