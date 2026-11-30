package com.example.WEG_Selection.notificacao.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Registro em memória das falhas de envio de e-mail (dashboard do administrador).
 */
@DisplayName("RegistroFalhasEmail · últimas falhas de envio")
class RegistroFalhasEmailTest {

    @Test
    @DisplayName("CT-ADM-01 · guarda a falha com destinatários, assunto, template e erro; mais recente primeiro")
    void guardaFalhasMaisRecentePrimeiro() {
        RegistroFalhasEmail registro = new RegistroFalhasEmail();

        registro.registrar(List.of("a@ficticio.test"), "Primeiro", "apresentacao-weg-selection.html",
                new MailSendException("SMTP fora do ar"));
        registro.registrar(List.of("b@ficticio.test"), "Segundo", "entrevista-agendada.html", null);

        assertThat(registro.listar()).extracting(RegistroFalhasEmail.FalhaEmail::assunto)
                .containsExactly("Segundo", "Primeiro");
        assertThat(registro.listar().get(1).erro()).isEqualTo("MailSendException: SMTP fora do ar");
        assertThat(registro.listar().get(0).erro()).isEqualTo("Erro desconhecido");
    }

    @Test
    @DisplayName("CT-ADM-02 · guarda no máximo o limite e corta mensagens de erro longas")
    void respeitaLimiteECortaErro() {
        RegistroFalhasEmail registro = new RegistroFalhasEmail();
        for (int i = 0; i < RegistroFalhasEmail.LIMITE + 15; i++) {
            registro.registrar(List.of("x@ficticio.test"), "E-mail " + i, "t.html",
                    new IllegalStateException("x".repeat(500)));
        }

        assertThat(registro.listar()).hasSize(RegistroFalhasEmail.LIMITE);
        assertThat(registro.listar().getFirst().assunto()).isEqualTo("E-mail " + (RegistroFalhasEmail.LIMITE + 14));
        assertThat(registro.listar().getFirst().erro()).hasSizeLessThan(210).endsWith("...");
    }
}
