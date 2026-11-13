package com.example.WEG_Selection.usuario.dto;

import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Dados aceitos no cadastro de um colaborador. A senha chega em texto puro e é gravada
 * apenas como hash BCrypt pelo serviço (RF01-A5).
 *
 * <p>Atende RF02-A2 (specs/000-login-perfis-e-permissoes).</p>
 *
 * @param nome      nome do usuário
 * @param email     e-mail único do usuário
 * @param senha     senha em texto puro, usada apenas para gerar o hash
 * @param matricula matrícula única do usuário
 * @param ativo     indica se o usuário está ativo
 * @param role      perfil do usuário
 * @param unidade   unidade do usuário
 */
@Schema(name = "UsuarioRequest", description = "Dados para cadastro de um colaborador.")
public record UsuarioRequestDTO(

        @Schema(description = "Nome do usuário.", example = "Maria Souza", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank String nome,

        @Schema(description = "E-mail único do usuário.", example = "maria.souza@weg.net", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank @Email String email,

        @Schema(description = "Senha em texto puro; gravada apenas como hash BCrypt.", example = "Senha@123", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank String senha,

        @Schema(description = "Matrícula única do usuário.", example = "W123456", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank String matricula,
        
        @Schema(description = "Telefone do usuário", example = "47 903902332", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank String telefone,

        @Schema(description = "Indica se o usuário está ativo.", example = "true")
        Boolean ativo,

        @Schema(description = "Perfil do usuário.", example = "COORDENADOR", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull Role role,

        @Schema(description = "Unidade do usuário.")
        UnidadeResponseDTO unidade
) {}
