package com.example.WEG_Selection.acesso.service;

import com.example.WEG_Selection.acesso.model.enums.Permissao;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Fonte única da verdade da matriz perfil → permissões (spec 000, seção 4).
 *
 * <p>Concentra o mapeamento fixo entre cada {@link Role} e o conjunto de {@link Permissao}
 * correspondente, conforme determinado pela constituição, regra 3: nenhum outro ponto do
 * código pode comparar o nome do perfil. {@code ADMINISTRADOR} sempre tem todas as permissões.</p>
 *
 * <p>Atende RF01-A1, RF01-A3 e RF02-A4 (specs/000-login-perfis-e-permissoes).</p>
 */
@Component
public class MatrizPermissoes {

    private static final Set<Permissao> TODAS =
            Collections.unmodifiableSet(EnumSet.allOf(Permissao.class));

    private static final Set<Permissao> COORDENADOR_PERMISSOES = Set.of(
            Permissao.APRENDIZ_VISUALIZAR,
            Permissao.ACADEMICO_VISUALIZAR,
            Permissao.CONVERSA_VISUALIZAR,
            Permissao.CONVERSA_CRIAR,
            Permissao.APRENDIZ_EDITAR,
            Permissao.RANKING_VISUALIZAR,
            Permissao.TURMA_EDITAR,
            Permissao.INDICACAO_VISUALIZAR,
            Permissao.INDICACAO_CRIAR,
            Permissao.INDICACAO_CANCELAR,
            Permissao.OPORTUNIDADE_VISUALIZAR,
            Permissao.CANDIDATOS_VISUALIZAR,
            Permissao.ENTREVISTA_VISUALIZAR,
            Permissao.INDICADORES_VISUALIZAR,
            Permissao.HISTORICO_COORDENADOR
    );

    private static final Set<Permissao> AUTOR_PROCESSO_PERMISSOES = Set.of(
            Permissao.APRENDIZ_VISUALIZAR,
            Permissao.INDICACAO_VISUALIZAR,
            Permissao.INDICACAO_ALTERAR_STATUS,
            Permissao.OPORTUNIDADE_VISUALIZAR,
            Permissao.OPORTUNIDADE_CRIAR,
            Permissao.OPORTUNIDADE_EDITAR,
            Permissao.OPORTUNIDADE_ALTERAR_STATUS,
            Permissao.ENTREVISTA_VISUALIZAR,
            Permissao.ENTREVISTA_CRIAR,
            Permissao.ENTREVISTA_EDITAR,
            Permissao.RESULTADO_REGISTRAR,
            Permissao.INDICADORES_VISUALIZAR
    );

    private static final Set<Permissao> GESTAO_CTW_PERMISSOES = Set.of(
            Permissao.APRENDIZ_VISUALIZAR,
            Permissao.INDICACAO_VISUALIZAR,
            Permissao.OPORTUNIDADE_VISUALIZAR,
            Permissao.ALOCACAO_CRIAR,
            Permissao.APROVADOS_VISUALIZAR,
            Permissao.INDICADORES_VISUALIZAR,
            Permissao.HISTORICO_VISUALIZAR
    );

    /**
     * Devolve o conjunto fixo de permissões do perfil informado.
     *
     * @param perfil perfil do usuário
     * @return conjunto imutável de permissões do perfil; para {@code ADMINISTRADOR}, todas as permissões
     * @throws IllegalArgumentException se {@code perfil} for nulo
     */
    public Set<Permissao> permissoesDe(Role perfil) {
        if (perfil == null) {
            throw new IllegalArgumentException("O perfil é obrigatório");
        }

        return switch (perfil) {
            case COORDENADOR -> COORDENADOR_PERMISSOES;
            case AUTOR_PROCESSO -> AUTOR_PROCESSO_PERMISSOES;
            case GESTAO_CTW -> GESTAO_CTW_PERMISSOES;
            case ADMINISTRADOR -> TODAS;
        };
    }
}
