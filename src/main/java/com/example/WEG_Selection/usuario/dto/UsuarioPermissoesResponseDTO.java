package com.example.WEG_Selection.usuario.dto;

import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.usuario.model.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Set;

/**
 * DTO de leitura com o perfil e o escopo de um usuário, usado na tela de permissões
 * (somente leitura). Não expõe senha nem hash.
 *
 * <p>Atende RF02-A4 (specs/000-login-perfis-e-permissoes).</p>
 *
 * @param id        identificador do usuário
 * @param nome      nome do usuário
 * @param role      perfil do usuário
 * @param unidadeId identificador da unidade do usuário, se houver
 * @param turmasIds identificadores das turmas vinculadas ao usuário
 */
@Schema(name = "UsuarioPermissoes", description = "Perfil e escopo do usuário para a tela de permissões (somente leitura).")
public record UsuarioPermissoesResponseDTO(

        @Schema(description = "Identificador do usuário.", example = "1")
        Long id,

        @Schema(description = "Nome do usuário.", example = "Maria Souza")
        String nome,

        @Schema(description = "Perfil do usuário.", example = "COORDENADOR")
        Role role,

        @Schema(description = "Identificador da unidade do usuário, se houver.", example = "10", nullable = true)
        Long unidadeId,

        @Schema(description = "Identificadores das turmas vinculadas ao usuário.", example = "[100, 101]")
        Set<Long> turmasIds
) {}
