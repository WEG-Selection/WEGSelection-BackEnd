package com.example.WEG_Selection.auth.dto;

import com.example.WEG_Selection.usuario.model.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.Instant;
import java.util.List;

@Builder
@Schema(name = "LoginResponse", description = "Resultado da autenticação, contendo o token de acesso e os dados mínimos do usuário")
public record LoginResponse(

        @Schema(
                description = "Token de acesso (JWT) a ser enviado nas requisições autenticadas",
                example = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJtYXJpYS5zb3V6YUB3ZWcubmV0In0.abc123"
        )
        String token,

        @Schema(
                description = "Tipo do token de acesso",
                example = "Bearer"
        )
        String tipo,

        @Schema(
                description = "Data e hora de expiração do token (UTC)",
                example = "2026-10-16T18:30:00Z"
        )
        Instant expiraEm,

        @Schema(description = "Dados mínimos do usuário autenticado")
        UsuarioAutenticado usuario
) {

    public LoginResponse {
        if (tipo == null || tipo.isBlank()) {
            tipo = "Bearer";
        }
    }

    @Builder
    @Schema(name = "UsuarioAutenticado", description = "Dados mínimos do usuário autenticado")
    public record UsuarioAutenticado(

            @Schema(
                    description = "Identificador do usuário",
                    example = "1"
            )
            Long id,

            @Schema(
                    description = "Nome do usuário",
                    example = "Maria Souza"
            )
            String nome,

            @Schema(
                    description = "Perfil de acesso do usuário",
                    example = "COORDENADOR"
            )
            Role perfil,

            @Schema(
                    description = "Permissões concedidas ao usuário",
                    example = "[\"usuario:ler\", \"processo:criar\"]"
            )
            List<String> permissoes
    ) {
    }
}
