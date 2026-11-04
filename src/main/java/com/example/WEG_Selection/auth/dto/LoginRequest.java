package com.example.WEG_Selection.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Credenciais de autenticação enviadas no login.
 *
 * <p>Atende RF01-A1 e RF01-A2 (specs/000-login-perfis-e-permissoes).</p>
 *
 * @param email e-mail do usuário
 * @param senha senha do usuário
 */
@Schema(name = "LoginRequest", description = "Credenciais para autenticação no sistema")
public record LoginRequest(

        @Schema(
                description = "E-mail",
                example = "maria.souza@weg.net",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "O identificador é obrigatório")
        String email,

        @Schema(
                description = "Senha do usuário",
                example = "Senha@123",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "A senha é obrigatória")
        String senha
) {
}
