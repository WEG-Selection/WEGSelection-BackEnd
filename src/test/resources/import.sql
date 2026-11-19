-- Executado pelo Hibernate depois de criar o schema H2 do perfil test (ddl-auto: create-drop).
-- Reproduz no H2 o índice único parcial da indicação, que no PostgreSQL é criado por
-- docker/initdb/03-indices-unicos.sql. O H2 não aceita índice com WHERE, então a coluna
-- gerada vale 1 enquanto a indicação está ativa e NULL quando RETIRADA; índices únicos
-- ignoram NULL, e o resultado é o mesmo: uma indicação ativa por aprendiz e oportunidade
-- (RF14-A3, constituição regra 5, NC-04).
ALTER TABLE indicacao ADD COLUMN indicacao_ativa INTEGER GENERATED ALWAYS AS (CASE WHEN status <> 'RETIRADA' THEN 1 END);
CREATE UNIQUE INDEX ux_indicacao_ativa ON indicacao (oportunidade_id, aprendiz_id, indicacao_ativa);
