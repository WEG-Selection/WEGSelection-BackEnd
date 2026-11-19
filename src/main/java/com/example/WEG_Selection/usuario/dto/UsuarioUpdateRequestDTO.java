package com.example.WEG_Selection.usuario.dto;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;
import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.usuario.model.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * Dados aceitos na edição de um usuário. A unidade é referenciada pelo seu DTO
 * (somente id e dados cadastrais), sem entidades JPA.
 *
 * <p>Atende RF02-A1 e RF02-A2 (specs/000-login-perfis-e-permissoes).</p>
 *
 * @param nome        nome do usuário
 * @param email       e-mail do usuário
 * @param matricula   matrícula do usuário
 * @param ativo       indica se o usuário está ativo
 * @param role        perfil do usuário
 * @param criadoEm    instante de criação
 * @param atualizadoEm instante da última atualização
 * @param unidade     unidade do usuário
 */
@Schema(name = "UsuarioUpdateRequest", description = "Dados para edição de um usuário.")
public record UsuarioUpdateRequestDTO(

        @Schema(description = "Nome do usuário.", example = "Maria Fictícia", maxLength = 150)
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres")
        String nome,

        @Schema(description = "E-mail do usuário.", example = "maria.ficticia@ficticio.test")
        @Email(message = "O e-mail deve ter um formato válido")
        String email,

        @Schema(description = "Matrícula do usuário.", example = "W123456")
        String matricula,

        @Schema(description = "Indica se o usuário está ativo.", example = "true")
        Boolean ativo,

        @Schema(description = "Perfil do usuário.", example = "COORDENADOR")
        Role role,

        @Schema(description = "Instante de criação (ISO-8601).", example = "2026-02-01T10:00:00")
        LocalDateTime criadoEm,

        @Schema(description = "Instante da última atualização (ISO-8601).", example = "2026-02-01T10:00:00")
        LocalDateTime atualizadoEm,

        @Schema(description = "Unidade do usuário.")
        UnidadeResponseDTO unidade
) {
}
