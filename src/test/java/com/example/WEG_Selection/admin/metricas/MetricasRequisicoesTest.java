package com.example.WEG_Selection.admin.metricas;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.HandlerMapping;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Contadores de desempenho da API (RF24, specs/010-observabilidade-do-administrador). Teste de
 * regra puro, sem banco nem servidor.
 */
class MetricasRequisicoesTest {

    private static final Instant AGORA = Instant.parse("2026-12-08T14:30:20Z");

    private MetricasRequisicoes metricas() {
        return new MetricasRequisicoes(Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("RF24-A1: soma requisições, erros 4xx e 5xx e tempos por rota")
    void rf24_a1_totais_por_rota() {
        MetricasRequisicoes metricas = metricas();
        metricas.registrar("GET /api/v1/aprendizes/{id}", 200, 100);
        metricas.registrar("GET /api/v1/aprendizes/{id}", 404, 20);
        metricas.registrar("GET /api/v1/aprendizes/{id}", 500, 300);

        MetricasRequisicoes.SituacaoRota rota = metricas.rotas().get(0);
        assertEquals(3, rota.requisicoes());
        assertEquals(1, rota.erros4xx());
        assertEquals(1, rota.erros5xx());
        assertEquals(140, rota.mediaMs());
        assertEquals(300, rota.maximoMs());
    }

    @Test
    @DisplayName("RF24-A2: linha do tempo tem 60 minutos, do mais antigo ao atual, com erros 5xx")
    void rf24_a2_linha_do_tempo_de_60_minutos() {
        MetricasRequisicoes metricas = metricas();
        metricas.registrar("GET /api/v1/turmas", 200, 10);
        metricas.registrar("GET /api/v1/turmas", 503, 30);

        List<MetricasRequisicoes.SituacaoMinuto> linha = metricas.linhaDoTempo();
        assertEquals(60, linha.size());
        MetricasRequisicoes.SituacaoMinuto atual = linha.get(59);
        assertEquals(Instant.parse("2026-12-08T14:30:00Z"), atual.inicio());
        assertEquals(2, atual.requisicoes());
        assertEquals(1, atual.erros());
        assertEquals(20, atual.mediaMs());
        assertEquals(0, linha.get(0).requisicoes());
    }

    @Test
    @DisplayName("RF24-A2: conta logins aceitos, recusados e bloqueados")
    void rf24_a2_resultado_dos_logins() {
        MetricasRequisicoes metricas = metricas();
        metricas.registrar(MetricasRequisicoes.ROTA_LOGIN, 200, 50);
        metricas.registrar(MetricasRequisicoes.ROTA_LOGIN, 401, 50);
        metricas.registrar(MetricasRequisicoes.ROTA_LOGIN, 401, 50);
        metricas.registrar(MetricasRequisicoes.ROTA_LOGIN, 429, 5);

        MetricasRequisicoes.SituacaoLogins logins = metricas.logins();
        assertEquals(1, logins.sucesso());
        assertEquals(2, logins.falha());
        assertEquals(1, logins.bloqueados());
    }

    @Test
    @DisplayName("RF24-A1: percentil 95 das últimas requisições")
    void rf24_a1_percentil_95() {
        MetricasRequisicoes metricas = metricas();
        for (int i = 1; i <= 100; i++) {
            metricas.registrar("GET /api/v1/oportunidades", 200, i);
        }
        assertEquals(95, metricas.percentil95());
    }

    @Test
    @DisplayName("RF24-A1: rota usa o padrão do controller ou troca números por {id}")
    void rf24_a1_rota_sem_ids() {
        MockHttpServletRequest comPadrao = new MockHttpServletRequest("GET", "/api/v1/aprendizes/42");
        comPadrao.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/v1/aprendizes/{id}");
        assertEquals("/api/v1/aprendizes/{id}", MetricasRequisicoesFilter.rota(comPadrao));

        MockHttpServletRequest semPadrao = new MockHttpServletRequest("POST", "/api/v1/admin/correcoes/indicacoes/7/desfazer");
        assertEquals("/api/v1/admin/correcoes/indicacoes/{id}/desfazer", MetricasRequisicoesFilter.rota(semPadrao));
    }
}
