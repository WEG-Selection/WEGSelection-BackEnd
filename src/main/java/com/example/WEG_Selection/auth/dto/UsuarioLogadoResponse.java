package com.example.WEG_Selection.auth.dto;

import com.example.WEG_Selection.usuario.model.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.util.List;

/**
 * Resposta do endpoint {@code GET /auth/me}: dados do usuário logado, seu perfil, as permissões
 * efetivas do perfil e o escopo (unidade e turmas). Nunca carrega senha, hash nem token.
 *
 * <p>Atende RF01-A3 (specs/000-login-perfis-e-permissoes).</p>
 *
 * @param id         identificador do usuário
 * @param nome       nome do usuário
 * @param perfil     perfil de acesso do usuário
 * @param permissoes permissões efetivas do perfil
 * @param escopo     escopo do usuário (unidade e turmas)
 */
@Builder
@Schema(name = "UsuarioLogado", description = "Usuário logado, com perfil, permissões efetivas e escopo. Nunca inclui senha, hash nem token.")
public record UsuarioLogadoResponse(

        @Schema(description = "Identificador do usuário", example = "1")
        Long id,

        @Schema(description = "Nome do usuário", example = "Maria Souza")
        String nome,

        @Schema(description = "Perfil de acesso (role) do usuário", example = "COORDENADOR")
        Role perfil,

        @Schema(
                description = "Permissões efetivas do perfil, lidas da matriz perfil -> permissões",
                example = "[\"APRENDIZ_VISUALIZAR\", \"TURMA_EDITAR\"]"
        )
        List<String> permissoes,

        @Schema(description = "Escopo do usuário: unidade principal e turmas vinculadas")
        Escopo escopo,

        @Schema(description = "Caminho da foto de perfil, ou nulo se não houver", example = "/uploads/usuarios/usuario-1-3f2a.jpg", nullable = true)
        String fotoUrl
) {

    /**
     * Escopo do usuário usada pelo front para limitar dados lidos (constituição, regra 2).
     *
     * @param unidadeId id da unidade do usuário, se houver
     * @param turmaIds ids das turmas vinculadas ao usuário (vazio quando não há turmas)
     */
    @Builder
    @Schema(name = "EscopoUsuario", description = "Escopo do usuário: unidade principal e turmas vinculadas.")
    public record Escopo(

            @Schema(description = "Identificador da unidade do usuário, se houver", example = "10", nullable = true)
            Long unidadeId,

            @Schema(description = "Identificadores das turmas vinculadas ao usuário", example = "[100, 101]")
            List<Long> turmaIds
    ) {
    }
}