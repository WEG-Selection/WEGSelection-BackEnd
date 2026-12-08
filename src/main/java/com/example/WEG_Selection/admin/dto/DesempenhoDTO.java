package com.example.WEG_Selection.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/**
 * Desempenho e saúde da API para o dashboard de observabilidade do administrador.
 *
 * <p>Os contadores ficam em memória e contam desde {@code monitoradoDesde}. Atende RF24
 * (specs/010-observabilidade-do-administrador).</p>
 *
 * @param monitoradoDesde      quando a API subiu (início da contagem)
 * @param tempoNoArSegundos    segundos desde que a API subiu
 * @param requisicoes          total de requisições atendidas
 * @param erros4xx             respostas 4xx (pedido inválido, sem permissão, não encontrado)
 * @param erros5xx             respostas 5xx (erro do servidor)
 * @param tempoMedioMs         tempo médio de resposta
 * @param tempoP95Ms           95% das últimas requisições responderam até este tempo
 * @param logins               resultado dos logins
 * @param porMinuto            linha do tempo dos últimos 60 minutos
 * @param rotasMaisLentas      até 5 rotas com maior tempo médio
 * @param rotasComMaisErros    até 5 rotas com mais erros (5xx primeiro)
 * @param banco                situação da conexão com o banco
 * @param memoria              memória da JVM
 */
@Schema(description = "Desempenho e saúde da API")
public record DesempenhoDTO(
        @Schema(description = "Início da contagem (subida da API)", example = "2026-12-08T11:00:00Z")
        Instant monitoradoDesde,
        @Schema(description = "Segundos desde que a API subiu", example = "3600")
        long tempoNoArSegundos,
        @Schema(description = "Requisições atendidas", example = "1520")
        long requisicoes,
        @Schema(description = "Respostas 4xx", example = "32")
        long erros4xx,
        @Schema(description = "Respostas 5xx", example = "1")
        long erros5xx,
        @Schema(description = "Tempo médio de resposta (ms)", example = "48")
        long tempoMedioMs,
        @Schema(description = "Percentil 95 do tempo de resposta (ms)", example = "210")
        long tempoP95Ms,
        Logins logins,
        List<Minuto> porMinuto,
        List<Rota> rotasMaisLentas,
        List<Rota> rotasComMaisErros,
        Banco banco,
        Memoria memoria
) {

    /**
     * @param sucesso    logins aceitos
     * @param falha      logins recusados
     * @param bloqueados logins barrados por excesso de tentativas (429)
     */
    @Schema(description = "Resultado dos logins desde a subida da API")
    public record Logins(
            @Schema(example = "40") long sucesso,
            @Schema(example = "6") long falha,
            @Schema(example = "1") long bloqueados) {
    }

    /**
     * @param inicio      início do minuto
     * @param requisicoes requisições no minuto
     * @param erros       respostas 5xx no minuto
     * @param mediaMs     tempo médio no minuto
     */
    @Schema(description = "Um minuto da linha do tempo")
    public record Minuto(
            @Schema(example = "2026-12-08T14:05:00Z") Instant inicio,
            @Schema(example = "12") long requisicoes,
            @Schema(example = "0") long erros,
            @Schema(example = "35") long mediaMs) {
    }

    /**
     * @param rota        método e rota, com {id} no lugar dos ids
     * @param requisicoes requisições atendidas
     * @param erros4xx    respostas 4xx
     * @param erros5xx    respostas 5xx
     * @param mediaMs     tempo médio
     * @param maximoMs    maior tempo
     */
    @Schema(description = "Totais de uma rota")
    public record Rota(
            @Schema(example = "GET /api/v1/aprendizes/{id}") String rota,
            @Schema(example = "120") long requisicoes,
            @Schema(example = "3") long erros4xx,
            @Schema(example = "0") long erros5xx,
            @Schema(example = "80") long mediaMs,
            @Schema(example = "640") long maximoMs) {
    }

    /**
     * @param disponivel se a conexão respondeu
     * @param latenciaMs tempo para obter e validar a conexão
     */
    @Schema(description = "Situação do banco de dados")
    public record Banco(
            @Schema(example = "true") boolean disponivel,
            @Schema(example = "4") long latenciaMs) {
    }

    /**
     * @param usadaMb  memória em uso
     * @param maximaMb memória máxima da JVM
     * @param threads  threads ativas
     */
    @Schema(description = "Memória da JVM")
    public record Memoria(
            @Schema(example = "180") long usadaMb,
            @Schema(example = "512") long maximaMb,
            @Schema(example = "34") int threads) {
    }
}
