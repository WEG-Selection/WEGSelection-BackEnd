
package com.example.WEG_Selection.notificacao.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "weg-selection.notificacoes")
public record NotificacaoProperties(
        List<Contato> recepcao
) {
    public record Contato(
            String nome,
            String email
    ) {}
}
