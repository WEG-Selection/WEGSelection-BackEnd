package com.example.WEG_Selection.acesso.service;

import com.example.WEG_Selection.acesso.model.enums.Permissao;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifica a matriz perfil → permissões (spec 000, seção 4).
 *
 * <p>Teste de regra puro, sem banco nem Spring (constituição, regra 5): uma verificação por perfil.</p>
 *
 * <p>Atende RF01-A3 (specs/000-login-perfis-e-permissoes).</p>
 */
class MatrizPermissoesTest {

    private final MatrizPermissoes matriz = new MatrizPermissoes();

    @Test
    void rf01_a3_coordenador_recebe_as_permissoes_do_perfil() {
        Set<Permissao> esperado = EnumSet.of(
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
                // Incluída pelo PR #336 (histórico do coordenador); falta na matriz da spec 000.
                Permissao.HISTORICO_COORDENADOR
        );

        assertEquals(esperado, matriz.permissoesDe(Role.COORDENADOR));
    }

    @Test
    void rf01_a3_autor_processo_recebe_as_permissoes_do_perfil() {
        Set<Permissao> esperado = EnumSet.of(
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

        assertEquals(esperado, matriz.permissoesDe(Role.AUTOR_PROCESSO));
    }

    @Test
    void rf01_a3_gestao_ctw_recebe_as_permissoes_do_perfil() {
        Set<Permissao> esperado = EnumSet.of(
                Permissao.APRENDIZ_VISUALIZAR,
                Permissao.INDICACAO_VISUALIZAR,
                Permissao.OPORTUNIDADE_VISUALIZAR,
                Permissao.ALOCACAO_CRIAR,
                Permissao.APROVADOS_VISUALIZAR,
                Permissao.INDICADORES_VISUALIZAR,
                Permissao.HISTORICO_VISUALIZAR
        );

        assertEquals(esperado, matriz.permissoesDe(Role.GESTAO_CTW));
    }

    @Test
    void rf01_a3_administrador_recebe_todas_as_permissoes() {
        assertEquals(EnumSet.allOf(Permissao.class), matriz.permissoesDe(Role.ADMINISTRADOR));
    }
}
