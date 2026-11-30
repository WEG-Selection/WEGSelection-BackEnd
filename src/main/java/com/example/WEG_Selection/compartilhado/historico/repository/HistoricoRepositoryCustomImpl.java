package com.example.WEG_Selection.compartilhado.historico.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.sql.Connection;
import java.sql.PreparedStatement;

/** Implementa a gravação append-only e escolhe o schema conforme o banco conectado.
 * No PostgreSQL usa o schema do projeto; em H2 usa o schema ativo do teste.
 */
@Repository
@RequiredArgsConstructor
public class HistoricoRepositoryCustomImpl implements HistoricoRepositoryCustom {
    private final JdbcTemplate jdbcTemplate;

    /** Insere o evento na transação corrente usando SQL parametrizado.
     * @param tipo tipo da entidade; @param entidadeId id da entidade; @param evento código do evento
     * @param usuarioId id do autor; @param anterior status anterior; @param novo status novo
     * @param dados objeto JSON serializado
     */
    @Override
    @Transactional
    public void inserir(String tipo, Long entidadeId, String evento, Long usuarioId,
                        String anterior, String novo, String dados) {
        String schema = schemaAlvo();
        String sql = "INSERT INTO " + schema + ".historico_processo "
                + "(entidade_tipo, entidade_id, evento, usuario_id, criado_em, status_anterior, status_novo, dados) "
                + "VALUES (?, ?, ?, ?, now(), ?, ?, CAST(? AS jsonb))";
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setString(1, tipo);
            statement.setLong(2, entidadeId);
            statement.setString(3, evento);
            if (usuarioId == null) statement.setNull(4, java.sql.Types.BIGINT);
            else statement.setLong(4, usuarioId);
            statement.setString(5, anterior);
            statement.setString(6, novo);
            statement.setString(7, dados);
            return statement;
        });
    }

    private String schemaAlvo() {
        return jdbcTemplate.execute((Connection connection) -> {
            String produto = connection.getMetaData().getDatabaseProductName();
            return "PostgreSQL".equalsIgnoreCase(produto) ? "weg_selection" : "PUBLIC";
        });
    }
}
