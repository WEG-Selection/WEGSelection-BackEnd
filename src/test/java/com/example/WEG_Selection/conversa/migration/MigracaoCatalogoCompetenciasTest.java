package com.example.WEG_Selection.conversa.migration;

import com.example.WEG_Selection.compartilhado.NaoConformidade;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.FileCopyUtils;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifica o conteúdo da migração {@code V3} (spec 002): o catálogo fixo de
 * competências é carregado por migração, os índices de apoio são criados e a
 * migração não recria tabelas — {@code conversa}, {@code competencia_tag} e
 * {@code conversa_tag} já vêm da V1.
 *
 * <p>Teste leve, sem banco: valida o arquivo de migração (constituição, regra 5).</p>
 */
@NaoConformidade("NC-13")
class MigracaoCatalogoCompetenciasTest {

    private static final String CAMINHO = "db/migration/V3__competencias_catalogo_e_indices.sql";

    private String migracao() throws IOException {
        ClassPathResource recurso = new ClassPathResource(CAMINHO);
        try (var reader = new InputStreamReader(recurso.getInputStream(), StandardCharsets.UTF_8)) {
            return FileCopyUtils.copyToString(reader);
        }
    }

    @Test
    void rf05_a9_catalogo_de_competencias_e_carregado_por_migracao() throws IOException {
        String sql = migracao();

        assertTrue(sql.contains("INSERT INTO weg_selection.competencia_tag"),
                "A migração deve carregar o catálogo fixo de competências");
        assertTrue(sql.contains("'Comunicativo'"), "O catálogo deve conter as competências do negócio");
        assertTrue(sql.contains("ARRAY["), "Os sinônimos devem ser carregados como array");
    }

    @Test
    void rf06_a1_indices_de_apoio_a_listagem_sao_criados() throws IOException {
        String sql = migracao();

        assertTrue(sql.contains("ix_conversa_aprendiz_data"),
                "Deve existir índice de apoio da listagem por aprendiz e data");
        assertTrue(sql.contains("ix_conversa_tag_competencia"),
                "Deve existir índice de apoio do filtro por competência");
        assertTrue(sql.contains("ix_conversa_conteudo_tsvector"),
                "Deve existir índice GIN de busca por palavra-chave em português");
    }

    @Test
    void rf05_a9_migracao_nao_recria_tabelas_da_v1() throws IOException {
        String sql = migracao();

        assertFalse(sql.contains("CREATE TABLE"), "A migração não deve criar tabelas");
        assertFalse(sql.contains("DROP TABLE"), "A migração não deve remover tabelas");
        assertFalse(sql.contains("ALTER TABLE"), "A migração não deve alterar tabelas");
    }
}
