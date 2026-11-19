package com.example.WEG_Selection.aprendiz.service;

import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;

/**
 * Baixa a planilha de importação de uma turma de forma segura (N-05).
 *
 * <p>Antes, a importação abria qualquer endereço salvo na turma com {@code URL.openStream()}:
 * {@code file://} lia arquivos do servidor, endereços internos ficavam acessíveis (SSRF) e,
 * sem timeout, uma resposta lenta prendia a thread. Agora:</p>
 * <ul>
 *   <li>só {@code https} é aceito;</li>
 *   <li>o host não pode resolver para endereço local, privado, de link local ou multicast
 *       (ex.: {@code localhost}, {@code 10.x}, {@code 192.168.x}, {@code 169.254.169.254});</li>
 *   <li>redirecionamentos não são seguidos, para não escapar da verificação acima;</li>
 *   <li>a conexão tem timeout e o arquivo, tamanho máximo.</li>
 * </ul>
 */
@Component
public class LeitorPlanilhaRemota {

    /** Tamanho máximo aceito para a planilha. */
    static final int TAMANHO_MAXIMO_BYTES = 10 * 1024 * 1024;

    private static final Duration TIMEOUT_CONEXAO = Duration.ofSeconds(10);
    private static final Duration TIMEOUT_RESPOSTA = Duration.ofSeconds(30);

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT_CONEXAO)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    /**
     * Valida o endereço e baixa a planilha.
     *
     * @param endereco URL salva na turma
     * @return conteúdo da planilha, já em memória
     * @throws RequisicaoInvalidaException se o endereço não for permitido ou o download falhar (400)
     */
    public InputStream baixar(String endereco) {
        URI uri = validar(endereco);
        HttpRequest requisicao = HttpRequest.newBuilder(uri).timeout(TIMEOUT_RESPOSTA).GET().build();
        try {
            HttpResponse<InputStream> resposta = httpClient.send(requisicao, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream corpo = resposta.body()) {
                if (resposta.statusCode() != 200) {
                    throw new RequisicaoInvalidaException(
                            "Não foi possível baixar a planilha da turma (HTTP " + resposta.statusCode() + ").");
                }
                byte[] conteudo = corpo.readNBytes(TAMANHO_MAXIMO_BYTES + 1);
                if (conteudo.length > TAMANHO_MAXIMO_BYTES) {
                    throw new RequisicaoInvalidaException("A planilha da turma passa do limite de 10 MB.");
                }
                return new ByteArrayInputStream(conteudo);
            }
        } catch (IOException e) {
            throw new RequisicaoInvalidaException("Não foi possível baixar a planilha da turma.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RequisicaoInvalidaException("O download da planilha foi interrompido.");
        }
    }

    /**
     * Confere se o endereço pode ser baixado: {@code https} e host público.
     *
     * @param endereco URL salva na turma
     * @return o endereço convertido em {@link URI}
     * @throws RequisicaoInvalidaException se o endereço não for permitido (400)
     */
    URI validar(String endereco) {
        if (endereco == null || endereco.isBlank()) {
            throw new RequisicaoInvalidaException("A turma não possui URL de planilha cadastrada.");
        }
        URI uri;
        try {
            uri = URI.create(endereco.strip());
        } catch (IllegalArgumentException e) {
            throw new RequisicaoInvalidaException("A URL da planilha é inválida.");
        }
        if (uri.getScheme() == null || !"https".equals(uri.getScheme().toLowerCase(Locale.ROOT))) {
            throw new RequisicaoInvalidaException("A URL da planilha deve usar https://.");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new RequisicaoInvalidaException("A URL da planilha é inválida.");
        }
        try {
            for (InetAddress ip : InetAddress.getAllByName(host)) {
                if (enderecoInterno(ip)) {
                    throw new RequisicaoInvalidaException("A URL da planilha aponta para um endereço não permitido.");
                }
            }
        } catch (UnknownHostException e) {
            throw new RequisicaoInvalidaException("O endereço da planilha não foi encontrado.");
        }
        return uri;
    }

    private static boolean enderecoInterno(InetAddress endereco) {
        if (endereco.isAnyLocalAddress() || endereco.isLoopbackAddress() || endereco.isLinkLocalAddress()
                || endereco.isSiteLocalAddress() || endereco.isMulticastAddress()) {
            return true;
        }
        byte[] b = endereco.getAddress();
        // IPv6 ULA (fc00::/7) e faixa compartilhada de operadora 100.64.0.0/10
        boolean ipv6Privado = b.length == 16 && (b[0] & 0xFE) == 0xFC;
        boolean cgnat = b.length == 4 && (b[0] & 0xFF) == 100 && (b[1] & 0xC0) == 64;
        return ipv6Privado || cgnat;
    }
}
