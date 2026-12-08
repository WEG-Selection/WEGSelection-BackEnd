package com.example.WEG_Selection.admin.metricas;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Registra o filtro que mede as requisições da API antes de todos os outros (inclusive a
 * segurança), para contar também os 401 e 403.
 *
 * <p>Atende RF24-A1 (specs/010-observabilidade-do-administrador).</p>
 */
@Configuration
public class MetricasConfig {

    /**
     * Filtro de métricas aplicado a {@code /api/*}.
     *
     * @param metricas contadores em memória
     * @return registro do filtro
     */
    @Bean
    public FilterRegistrationBean<MetricasRequisicoesFilter> metricasRequisicoesFilter(MetricasRequisicoes metricas) {
        FilterRegistrationBean<MetricasRequisicoesFilter> registro =
                new FilterRegistrationBean<>(new MetricasRequisicoesFilter(metricas));
        registro.addUrlPatterns("/api/*");
        registro.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        registro.setName("metricasRequisicoesFilter");
        return registro;
    }
}
