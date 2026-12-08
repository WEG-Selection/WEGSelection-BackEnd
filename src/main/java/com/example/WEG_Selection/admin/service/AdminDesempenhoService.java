package com.example.WEG_Selection.admin.service;

import com.example.WEG_Selection.admin.dto.DesempenhoDTO;
import com.example.WEG_Selection.admin.metricas.MetricasRequisicoes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.lang.management.ManagementFactory;
import java.sql.Connection;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/**
 * Monta o desempenho da API para o dashboard de observabilidade do administrador: volume,
 * erros e tempo de resposta (geral, por minuto e por rota), logins, banco e memória.
 *
 * <p>Atende RF24 (specs/010-observabilidade-do-administrador).</p>
 */
@Service
@RequiredArgsConstructor
public class AdminDesempenhoService {

    /** Quantas rotas aparecem em cada ranking. */
    static final int LIMITE_ROTAS = 5;

    private final MetricasRequisicoes metricas;
    private final DataSource dataSource;

    /**
     * Fotografia atual do desempenho.
     *
     * @return desempenho da API desde a subida
     */
    public DesempenhoDTO desempenho() {
        List<MetricasRequisicoes.SituacaoRota> rotas = metricas.rotas();
        long requisicoes = rotas.stream().mapToLong(MetricasRequisicoes.SituacaoRota::requisicoes).sum();
        long erros4xx = rotas.stream().mapToLong(MetricasRequisicoes.SituacaoRota::erros4xx).sum();
        long erros5xx = rotas.stream().mapToLong(MetricasRequisicoes.SituacaoRota::erros5xx).sum();
        long somaMs = rotas.stream().mapToLong(r -> r.mediaMs() * r.requisicoes()).sum();

        List<DesempenhoDTO.Rota> maisLentas = rotas.stream()
                .sorted(Comparator.comparingLong(MetricasRequisicoes.SituacaoRota::mediaMs).reversed())
                .limit(LIMITE_ROTAS)
                .map(AdminDesempenhoService::paraRota)
                .toList();
        List<DesempenhoDTO.Rota> comMaisErros = rotas.stream()
                .filter(r -> r.erros4xx() + r.erros5xx() > 0)
                .sorted(Comparator.comparingLong(MetricasRequisicoes.SituacaoRota::erros5xx)
                        .thenComparingLong(MetricasRequisicoes.SituacaoRota::erros4xx).reversed())
                .limit(LIMITE_ROTAS)
                .map(AdminDesempenhoService::paraRota)
                .toList();

        MetricasRequisicoes.SituacaoLogins logins = metricas.logins();
        Runtime runtime = Runtime.getRuntime();
        long mb = 1024L * 1024L;

        return new DesempenhoDTO(
                metricas.monitoradoDesde(),
                Math.max(0, Duration.between(metricas.monitoradoDesde(), Instant.now()).toSeconds()),
                requisicoes, erros4xx, erros5xx,
                requisicoes == 0 ? 0 : somaMs / requisicoes,
                metricas.percentil95(),
                new DesempenhoDTO.Logins(logins.sucesso(), logins.falha(), logins.bloqueados()),
                metricas.linhaDoTempo().stream()
                        .map(m -> new DesempenhoDTO.Minuto(m.inicio(), m.requisicoes(), m.erros(), m.mediaMs()))
                        .toList(),
                maisLentas,
                comMaisErros,
                verificarBanco(),
                new DesempenhoDTO.Memoria((runtime.totalMemory() - runtime.freeMemory()) / mb,
                        runtime.maxMemory() / mb, ManagementFactory.getThreadMXBean().getThreadCount()));
    }

    private DesempenhoDTO.Banco verificarBanco() {
        long inicio = System.nanoTime();
        boolean disponivel;
        try (Connection conexao = dataSource.getConnection()) {
            disponivel = conexao.isValid(2);
        } catch (Exception e) {
            disponivel = false;
        }
        return new DesempenhoDTO.Banco(disponivel, (System.nanoTime() - inicio) / 1_000_000);
    }

    private static DesempenhoDTO.Rota paraRota(MetricasRequisicoes.SituacaoRota r) {
        return new DesempenhoDTO.Rota(r.rota(), r.requisicoes(), r.erros4xx(), r.erros5xx(), r.mediaMs(), r.maximoMs());
    }
}
