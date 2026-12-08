package com.example.WEG_Selection.admin.metricas;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.regex.Pattern;

/**
 * Mede cada requisição da API ({@code /api/**}) e entrega método, rota, status e tempo para
 * {@link MetricasRequisicoes}. Roda antes da segurança, então também conta os 401 e 403.
 *
 * <p>A rota usa o padrão do controller (ex.: {@code /api/v1/aprendizes/{id}}); quando a
 * requisição não chega a um controller, os números do caminho viram {@code {id}}. Query string
 * e corpo nunca são lidos.</p>
 *
 * <p>Registrado em {@link MetricasConfig} (fora dos testes de fatia {@code @WebMvcTest}).
 * Atende RF24-A1 (specs/010-observabilidade-do-administrador).</p>
 */
@RequiredArgsConstructor
public class MetricasRequisicoesFilter extends OncePerRequestFilter {

    private static final Pattern NUMERO = Pattern.compile("/\\d+(?=/|$)");

    private final MetricasRequisicoes metricas;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String caminho = request.getRequestURI();
        return caminho == null || !caminho.startsWith(request.getContextPath() + "/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long inicio = System.nanoTime();
        boolean falhou = false;
        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException e) {
            falhou = true;
            throw e;
        } finally {
            long ms = (System.nanoTime() - inicio) / 1_000_000;
            int status = falhou && response.getStatus() < 400 ? 500 : response.getStatus();
            metricas.registrar(request.getMethod() + " " + rota(request), status, ms);
        }
    }

    /**
     * Rota sem ids: o padrão do controller quando existe, senão o caminho com números trocados
     * por {@code {id}}.
     *
     * @param request requisição atendida
     * @return rota normalizada
     */
    static String rota(HttpServletRequest request) {
        Object padrao = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (padrao instanceof String texto && !texto.isBlank()) {
            return texto;
        }
        String caminho = request.getRequestURI().substring(request.getContextPath().length());
        return NUMERO.matcher(caminho).replaceAll("/{id}");
    }
}
