package com.example.WEG_Selection.usuario.model.enums;

/**
 * Perfis de usuário do sistema (spec 000, seção 2).
 *
 * <p>Cada usuário tem um único perfil, que determina, via
 * {@link com.example.WEG_Selection.acesso.service.MatrizPermissoes}, o conjunto fixo
 * de permissões. O código nunca compara o nome do perfil (constituição, regra 3).</p>
 *
 * <p>Atende RF01-A1 (specs/000-login-perfis-e-permissoes).</p>
 */
public enum Role {
    COORDENADOR,
    AUTOR_PROCESSO,
    GESTAO_CTW,
    ADMINISTRADOR
}
