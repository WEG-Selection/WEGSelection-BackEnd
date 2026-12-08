package com.example.WEG_Selection.admin.metricas;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

/**
 * Contadores de desempenho da API em memória: requisições, erros e tempo de resposta por rota,
 * por minuto (últimos {@value #MINUTOS_GUARDADOS} minutos) e resultado dos logins.
 *
 * <p>Sem tabela nova, como as falhas de login e de e-mail: os números contam desde que a API
 * subiu ({@link #monitoradoDesde()}). Guarda só método, rota (com {@code {id}} no lugar dos
 * ids), status e tempo; nenhum dado pessoal.</p>
 *
 * <p>Atende RF24-A1 e RF24-A2 (specs/010-observabilidade-do-administrador).</p>
 */
@Component
public class MetricasRequisicoes {

    /** Minutos guardados na linha do tempo. */
    public static final int MINUTOS_GUARDADOS = 60;

    /** Tempos guardados para o cálculo do percentil 95. */
    static final int AMOSTRAS_PERCENTIL = 2000;

    /** Rota do login, usada para contar sucessos, falhas e bloqueios. */
    static final String ROTA_LOGIN = "POST /api/v1/auth/login";

    private final Clock relogio;
    private final Instant monitoradoDesde;
    private final Map<String, Rota> rotas = new ConcurrentHashMap<>();
    private final NavigableMap<Long, Minuto> minutos = new ConcurrentSkipListMap<>();
    private final Deque<Long> ultimosTempos = new ArrayDeque<>();
    private final LongAdder loginsSucesso = new LongAdder();
    private final LongAdder loginsFalha = new LongAdder();
    private final LongAdder loginsBloqueados = new LongAdder();

    /** Cria os contadores com o relógio do sistema. */
    public MetricasRequisicoes() {
        this(Clock.systemUTC());
    }

    /**
     * Cria os contadores com um relógio controlado (testes).
     *
     * @param relogio relógio usado para os minutos da linha do tempo
     */
    MetricasRequisicoes(Clock relogio) {
        this.relogio = relogio;
        this.monitoradoDesde = relogio.instant();
    }

    /**
     * Registra uma requisição atendida.
     *
     * @param rota          método e rota, ex.: {@code GET /api/v1/aprendizes/{id}}
     * @param status        status HTTP devolvido
     * @param duracaoMillis tempo de resposta em milissegundos
     */
    public void registrar(String rota, int status, long duracaoMillis) {
        long ms = Math.max(0, duracaoMillis);
        rotas.computeIfAbsent(rota, r -> new Rota()).registrar(status, ms);

        long minuto = relogio.instant().getEpochSecond() / 60;
        minutos.computeIfAbsent(minuto, m -> new Minuto()).registrar(status, ms);
        minutos.headMap(minuto - MINUTOS_GUARDADOS, true).clear();

        synchronized (ultimosTempos) {
            ultimosTempos.addLast(ms);
            if (ultimosTempos.size() > AMOSTRAS_PERCENTIL) {
                ultimosTempos.removeFirst();
            }
        }

        if (ROTA_LOGIN.equals(rota)) {
            if (status >= 200 && status < 300) {
                loginsSucesso.increment();
            } else if (status == 429) {
                loginsBloqueados.increment();
            } else if (status == 401 || status == 400) {
                loginsFalha.increment();
            }
        }
    }

    /** @return desde quando os contadores existem (subida da API) */
    public Instant monitoradoDesde() {
        return monitoradoDesde;
    }

    /** @return totais por rota, sem ordem definida */
    public List<SituacaoRota> rotas() {
        List<SituacaoRota> lista = new ArrayList<>();
        rotas.forEach((nome, rota) -> lista.add(rota.situacao(nome)));
        return lista;
    }

    /**
     * Linha do tempo dos últimos {@value #MINUTOS_GUARDADOS} minutos, do mais antigo para o
     * mais recente. Minutos sem requisição aparecem zerados.
     *
     * @return um item por minuto
     */
    public List<SituacaoMinuto> linhaDoTempo() {
        long atual = relogio.instant().getEpochSecond() / 60;
        List<SituacaoMinuto> lista = new ArrayList<>(MINUTOS_GUARDADOS);
        for (long m = atual - MINUTOS_GUARDADOS + 1; m <= atual; m++) {
            Minuto minuto = minutos.get(m);
            Instant inicio = Instant.ofEpochSecond(m * 60);
            lista.add(minuto == null ? new SituacaoMinuto(inicio, 0, 0, 0) : minuto.situacao(inicio));
        }
        return lista;
    }

    /**
     * Percentil 95 do tempo de resposta das últimas {@value #AMOSTRAS_PERCENTIL} requisições.
     *
     * @return tempo em milissegundos, ou 0 sem requisições
     */
    public long percentil95() {
        List<Long> tempos;
        synchronized (ultimosTempos) {
            tempos = new ArrayList<>(ultimosTempos);
        }
        if (tempos.isEmpty()) {
            return 0;
        }
        tempos.sort(Comparator.naturalOrder());
        int indice = (int) Math.ceil(tempos.size() * 0.95) - 1;
        return tempos.get(Math.max(0, Math.min(indice, tempos.size() - 1)));
    }

    /** @return logins aceitos, recusados por senha errada e barrados por excesso de tentativas */
    public SituacaoLogins logins() {
        return new SituacaoLogins(loginsSucesso.sum(), loginsFalha.sum(), loginsBloqueados.sum());
    }

    /**
     * Totais de uma rota.
     *
     * @param rota        método e rota
     * @param requisicoes requisições atendidas
     * @param erros4xx    respostas 4xx
     * @param erros5xx    respostas 5xx
     * @param mediaMs     tempo médio em milissegundos
     * @param maximoMs    maior tempo em milissegundos
     */
    public record SituacaoRota(String rota, long requisicoes, long erros4xx, long erros5xx, long mediaMs, long maximoMs) {
    }

    /**
     * Totais de um minuto.
     *
     * @param inicio      início do minuto
     * @param requisicoes requisições no minuto
     * @param erros       respostas 5xx no minuto
     * @param mediaMs     tempo médio no minuto
     */
    public record SituacaoMinuto(Instant inicio, long requisicoes, long erros, long mediaMs) {
    }

    /**
     * Resultado dos logins.
     *
     * @param sucesso    logins aceitos
     * @param falha      logins recusados (senha errada ou dados inválidos)
     * @param bloqueados logins barrados com 429
     */
    public record SituacaoLogins(long sucesso, long falha, long bloqueados) {
    }

    private static final class Rota {
        private final LongAdder total = new LongAdder();
        private final LongAdder erros4xx = new LongAdder();
        private final LongAdder erros5xx = new LongAdder();
        private final LongAdder somaMs = new LongAdder();
        private final AtomicLong maximoMs = new AtomicLong();

        void registrar(int status, long ms) {
            total.increment();
            somaMs.add(ms);
            maximoMs.accumulateAndGet(ms, Math::max);
            if (status >= 500) {
                erros5xx.increment();
            } else if (status >= 400) {
                erros4xx.increment();
            }
        }

        SituacaoRota situacao(String nome) {
            long n = total.sum();
            return new SituacaoRota(nome, n, erros4xx.sum(), erros5xx.sum(), n == 0 ? 0 : somaMs.sum() / n, maximoMs.get());
        }
    }

    private static final class Minuto {
        private final LongAdder total = new LongAdder();
        private final LongAdder erros = new LongAdder();
        private final LongAdder somaMs = new LongAdder();

        void registrar(int status, long ms) {
            total.increment();
            somaMs.add(ms);
            if (status >= 500) {
                erros.increment();
            }
        }

        SituacaoMinuto situacao(Instant inicio) {
            long n = total.sum();
            return new SituacaoMinuto(inicio, n, erros.sum(), n == 0 ? 0 : somaMs.sum() / n);
        }
    }
}
