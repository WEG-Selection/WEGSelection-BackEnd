package com.example.WEG_Selection.admin.dto;

import com.example.WEG_Selection.usuario.model.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * E-mail com falhas de login na janela atual (NC-19). Quando o e-mail não é de nenhum
 * usuário, os campos do usuário vêm nulos: são tentativas em contas que não existem.
 *
 * @param email           e-mail usado nas tentativas
 * @param usuarioId       usuário dono do e-mail, ou {@code null}
 * @param nome            nome do usuário, ou {@code null}
 * @param perfil          perfil do usuário, ou {@code null}
 * @param ativo           se o usuário está ativo, ou {@code null}
 * @param falhas          falhas seguidas na janela
 * @param primeiraFalhaEm início da janela
 * @param bloqueado       {@code true} se o login está barrado (429)
 * @param liberaEm        quando o e-mail volta a poder tentar
 */
@Schema(description = "E-mail com falhas de login")
public record FalhaLoginDTO(
        String email,
        Long usuarioId,
        String nome,
        Role perfil,
        Boolean ativo,
        int falhas,
        Instant primeiraFalhaEm,
        boolean bloqueado,
        Instant liberaEm
) {
}
