package com.example.WEG_Selection.notificacao.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Propriedades de notificação sob o prefixo {@code weg-selection.notificacoes}, incluindo
 * os contatos da recepção usados em cópia nos e-mails.
 *
 * <p>Apoia RF16-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 *
 * @param recepcao contatos da recepção
 */
@ConfigurationProperties(prefix = "weg-selection.notificacoes")
public record NotificacaoProperties(
        List<Contato> recepcao
) {
    /**
     * Contato de recepção com nome e e-mail.
     *
     * @param nome  nome do contato
     * @param email e-mail do contato
     */
    public record Contato(
            String nome,
            String email
    ) {}
}
