package com.example.WEG_Selection.acesso.model.enums;

/**
 * Catálogo das 25 permissões do sistema (spec 000, seção 4).
 *
 * <p>É a única nomenclatura de permissão usada na verificação de acesso: os serviços e
 * endpoints checam o código da permissão (ex.: {@code INDICACAO_CRIAR}), nunca o nome do
 * perfil (constituição, regra 3).</p>
 *
 * <p>Atende RF01-A1, RF01-A3 e RF02-A4 (specs/000-login-perfis-e-permissoes).</p>
 */
public enum Permissao {

    APRENDIZ_VISUALIZAR,
    ACADEMICO_VISUALIZAR,
    CONVERSA_VISUALIZAR,
    CONVERSA_CRIAR,
    APRENDIZ_EDITAR,
    RANKING_VISUALIZAR,
    TURMA_EDITAR,
    INDICACAO_VISUALIZAR,
    INDICACAO_CRIAR,
    INDICACAO_ALTERAR_STATUS,
    INDICACAO_CANCELAR,
    OPORTUNIDADE_VISUALIZAR,
    OPORTUNIDADE_CRIAR,
    OPORTUNIDADE_EDITAR,
    OPORTUNIDADE_ALTERAR_STATUS,
    CANDIDATOS_VISUALIZAR,
    ENTREVISTA_VISUALIZAR,
    ENTREVISTA_CRIAR,
    ENTREVISTA_EDITAR,
    RESULTADO_REGISTRAR,
    ALOCACAO_CRIAR,
    APROVADOS_VISUALIZAR,
    INDICADORES_VISUALIZAR,
    HISTORICO_VISUALIZAR,
    USUARIO_GERENCIAR,
    HISTORICO_COORDENADOR,
    /** Corrigir registros do processo feitos por engano (só o administrador, RF23). */
    PROCESSO_CORRIGIR
}
