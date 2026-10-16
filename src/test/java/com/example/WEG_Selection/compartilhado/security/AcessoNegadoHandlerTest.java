package com.example.WEG_Selection.compartilhado.security;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testa o {@link AcessoNegadoHandler}: acesso negado responde {@code 403 application/problem+json}
 * com mensagem genérica e sem detalhe interno (spec 000, RF01-A8).
 *
 * <p>Teste de regra puro, sem banco nem contexto Spring (constituição, regra 5).</p>
 */
class AcessoNegadoHandlerTest {

    @Test
    void rf01_a8_resposta_403_problem_json_sem_detalhe_interno() throws Exception {
        AcessoNegadoHandler handler = new AcessoNegadoHandler(new ProblemaJson(new ObjectMapper()));
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.handle(request, response, new AccessDeniedException("detalhe interno secreto"));

        assertEquals(403, response.getStatus());
        assertTrue(response.getContentType().startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE));

        String corpo = response.getContentAsString();
        assertTrue(corpo.contains("403"));
        assertFalse(corpo.contains("detalhe interno secreto"));
    }
}
