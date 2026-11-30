package com.example.WEG_Selection.auth.service;

import com.example.WEG_Selection.compartilhado.exception.MuitasTentativasException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regras do limite de tentativas de login (NC-19), com relógio controlado no teste.
 */
@DisplayName("LimiteTentativasLogin · bloqueio contra força bruta (NC-19)")
class LimiteTentativasLoginTest {

    private static final String EMAIL = "pessoa@ficticio.test";

    /** Relógio que o teste avança à mão. */
    private static final class RelogioManual extends Clock {
        private Instant agora = Instant.parse("2026-11-19T12:00:00Z");

        void avancar(Duration duracao) {
            agora = agora.plus(duracao);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return agora;
        }
    }

    private final RelogioManual relogio = new RelogioManual();
    private final LimiteTentativasLogin limite = new LimiteTentativasLogin(3, Duration.ofMinutes(15), relogio);

    @Test
    @DisplayName("CT-LIM-01 · abaixo do limite o login segue liberado")
    void abaixoDoLimiteSegueLiberado() {
        limite.registrarFalha(EMAIL);
        limite.registrarFalha(EMAIL);

        assertThatCode(() -> limite.exigirLiberado(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("CT-LIM-02 · no limite bloqueia, informando os segundos restantes")
    void noLimiteBloqueia() {
        // Dado
        for (int i = 0; i < 3; i++) {
            limite.registrarFalha(EMAIL);
        }
        relogio.avancar(Duration.ofMinutes(5));

        // Quando / Então
        assertThatThrownBy(() -> limite.exigirLiberado(EMAIL))
                .isInstanceOfSatisfying(MuitasTentativasException.class,
                        e -> assertThat(e.getSegundosParaLiberar()).isEqualTo(600));
    }

    @Test
    @DisplayName("CT-LIM-03 · depois da janela o e-mail é liberado e o contador recomeça")
    void depoisDaJanelaLibera() {
        for (int i = 0; i < 3; i++) {
            limite.registrarFalha(EMAIL);
        }
        relogio.avancar(Duration.ofMinutes(15));

        assertThatCode(() -> limite.exigirLiberado(EMAIL)).doesNotThrowAnyException();
        limite.registrarFalha(EMAIL);
        assertThatCode(() -> limite.exigirLiberado(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("CT-LIM-04 · e-mail é comparado sem diferenciar maiúsculas e espaços")
    void emailNormalizado() {
        limite.registrarFalha("Pessoa@Ficticio.TEST");
        limite.registrarFalha(" pessoa@ficticio.test ");
        limite.registrarFalha(EMAIL);

        assertThatThrownBy(() -> limite.exigirLiberado("PESSOA@FICTICIO.TEST"))
                .isInstanceOf(MuitasTentativasException.class);
    }

    @Test
    @DisplayName("CT-LIM-05 · sucesso zera o contador; outro e-mail não é afetado")
    void sucessoZeraEOutroEmailIndependente() {
        for (int i = 0; i < 3; i++) {
            limite.registrarFalha(EMAIL);
        }
        assertThatCode(() -> limite.exigirLiberado("outra@ficticio.test")).doesNotThrowAnyException();

        limite.registrarSucesso(EMAIL);
        assertThatCode(() -> limite.exigirLiberado(EMAIL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("CT-LIM-06 · situacoes lista e-mails com falha (mais falhas primeiro) e marca o bloqueado")
    void situacoesParaODashboard() {
        limite.registrarFalha("um@ficticio.test");
        for (int i = 0; i < 3; i++) {
            limite.registrarFalha(EMAIL);
        }

        assertThat(limite.situacoes()).extracting(LimiteTentativasLogin.SituacaoLogin::email)
                .containsExactly(EMAIL, "um@ficticio.test");
        assertThat(limite.situacoes().getFirst().bloqueado()).isTrue();
        assertThat(limite.situacoes().get(1).bloqueado()).isFalse();

        relogio.avancar(Duration.ofMinutes(15));
        assertThat(limite.situacoes()).isEmpty();
    }
}
