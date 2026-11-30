package com.example.WEG_Selection.admin.dto;

import com.example.WEG_Selection.usuario.model.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Usuário com pelo menos um problema.
 *
 * @param id        id do usuário
 * @param nome      nome
 * @param email     e-mail de login
 * @param perfil    perfil
 * @param ativo     se está ativo
 * @param problemas problemas encontrados
 */
@Schema(description = "Usuário com problemas")
public record UsuarioProblemaDTO(
        Long id,
        String nome,
        String email,
        Role perfil,
        boolean ativo,
        List<Problema> problemas
) {

    /**
     * Um problema do usuário.
     *
     * @param tipo      código do problema (ex.: BLOQUEADO_LOGIN, FALHA_EMAIL, COORDENADOR_SEM_TURMA)
     * @param descricao explicação para mostrar na tela
     */
    public record Problema(String tipo, String descricao) {
    }
}
