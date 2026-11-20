package com.example.WEG_Selection.auth.service;

import com.example.WEG_Selection.compartilhado.exception.MuitasTentativasException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limite de tentativas de login por e-mail, contra força bruta (NC-19).
 *
 * <p>Depois de {@code maxTentativas} falhas seguidas dentro da janela, novas tentativas para
 * aquele e-mail recebem {@code 429} até a janela vencer, <strong>sem</strong> conferir a
 * senha. Login com sucesso zera o contador. A chave é o e-mail normalizado, então e-mail
 * existente e inexistente são tratados igual (não revela quais e-mails têm conta).</p>
 *
 * <p>Os contadores ficam em memória: valem por instância da API e somem ao reiniciar.
 * Para várias instâncias, trocar por um armazenamento compartilhado.</p>
 */
@Component
public class LimiteTentativasLogin {

    /** Acima disso, entradas vencidas são limpas a cada falha registrada. */
    private static final int LIMPAR_ACIMA_DE = 10_000;

    private final int maxTentativas;
    private final Duration janela;
    private final Clock relogio;
    private final Map<String, Registro> registros = new ConcurrentHashMap<>();

    /**
     * Construtor usado pelo Spring, com o relógio do sistema.
     *
     * @param maxTentativas falhas permitidas dentro da janela
     * @param janelaMinutos duração da janela e do bloqueio, em minutos
     */
    @Autowired
    public LimiteTentativasLogin(
            @Value("${weg-selection.login.max-tentativas:5}") int maxTentativas,
            @Value("${weg-selection.login.janela-minutos:15}") long janelaMinutos) {
        this(maxTentativas, Duration.ofMinutes(janelaMinutos), Clock.systemUTC());
    }

    /**
     * Construtor com relógio controlável, para testes.
     *
     * @param maxTentativas falhas permitidas dentro da janela
     * @param janela        duração da janela e do bloqueio
     * @param relogio       fonte da hora atual
     */
    public LimiteTentativasLogin(int maxTentativas, Duration janela, Clock relogio) {
        this.maxTentativas = maxTentativas;
        this.janela = janela;
        this.relogio = relogio;
    }

    /**
     * Barra a tentativa se o e-mail estiver bloqueado.
     *
     * @param email e-mail informado no login
     * @throws MuitasTentativasException se o limite foi atingido e a janela ainda não venceu (429)
     */
    public void exigirLiberado(String email) {
        Registro registro = registros.get(chave(email));
        if (registro == null) {
            return;
        }
        Instant agora = relogio.instant();
        if (registro.vencido(agora, janela)) {
            registros.remove(chave(email), registro);
            return;
        }
        if (registro.falhas() >= maxTentativas) {
            long segundos = Math.max(1, Duration.between(agora, registro.inicio().plus(janela)).toSeconds());
            throw new MuitasTentativasException(segundos);
        }
    }

    /**
     * Conta uma falha de login para o e-mail.
     *
     * @param email e-mail informado no login
     */
    public void registrarFalha(String email) {
        Instant agora = relogio.instant();
        registros.compute(chave(email), (k, atual) ->
                atual == null || atual.vencido(agora, janela)
                        ? new Registro(1, agora)
                        : new Registro(atual.falhas() + 1, atual.inicio()));
        if (registros.size() > LIMPAR_ACIMA_DE) {
            registros.entrySet().removeIf(e -> e.getValue().vencido(agora, janela));
        }
    }

    /**
     * Zera o contador após um login com sucesso.
     *
     * @param email e-mail informado no login
     */
    public void registrarSucesso(String email) {
        registros.remove(chave(email));
    }

    private static String chave(String email) {
        return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
    }

    private record Registro(int falhas, Instant inicio) {
        boolean vencido(Instant agora, Duration janela) {
            return !agora.isBefore(inicio.plus(janela));
        }
    }
}
