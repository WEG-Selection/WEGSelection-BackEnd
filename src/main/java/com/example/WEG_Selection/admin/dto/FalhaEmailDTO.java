package com.example.WEG_Selection.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

/**
 * Falha de envio de e-mail.
 *
 * @param momento         quando falhou
 * @param destinatarios   para quem ia o e-mail
 * @param assunto         assunto
 * @param template        template usado (indica o tipo: boas-vindas, entrevista, aprovação...)
 * @param erro            tipo e mensagem do erro, resumidos
 * @param usuariosIds     usuários do sistema entre os destinatários
 */
@Schema(description = "Falha de envio de e-mail")
public record FalhaEmailDTO(
        Instant momento,
        List<String> destinatarios,
        String assunto,
        String template,
        String erro,
        List<Long> usuariosIds
) {
}
