-- =============================================================================
-- Remove do schema weg_selection tabelas, colunas e FKs que o sistema não usa mais.
--
-- Como foi levantado: o schema que o código espera (Hibernate com ddl-auto=create num
-- banco vazio) foi comparado com o banco real. Fica de fora tudo o que alguma spec
-- ainda exige, mesmo sem uso no código (aprendiz_nota, aprendiz_historico_academico e
-- flyway_schema_history; ver specs 001, 004 e 007).
--
-- Removido:
--   1. notificacao e notificacao_destinatario: o código que as usava saiu no PR #348
--      (os e-mails são enviados direto, sem registro nessas tabelas).
--   2. historico_processo.oportunidade_id, indicacao_id e aprendiz_id (e as 3 FKs):
--      o histórico grava entidade_tipo + entidade_id; essas colunas nunca são preenchidas
--      e repetiam o que a indicação já diz (oportunidade e aprendiz). Também sai
--      historico_processo.descricao, nunca preenchida.
--   3. alocacao.observacao, usuario.telefone e oportunidade_coordenador.atribuido_em:
--      não existem nas entidades, na API nem nas specs (telefone é dado pessoal sem uso).
--
-- No Neon: crie antes um branch de backup (painel do Neon > Branches > Create branch).
-- Pode rodar mais de uma vez. Tudo numa transação: se algo falhar, nada muda.
-- No ambiente de desenvolvimento (docker/docker-compose.dev.yml) roda sozinho.
-- =============================================================================

BEGIN;

DROP TABLE IF EXISTS weg_selection.notificacao_destinatario;
DROP TABLE IF EXISTS weg_selection.notificacao;

ALTER TABLE weg_selection.historico_processo
    DROP COLUMN IF EXISTS oportunidade_id,
    DROP COLUMN IF EXISTS indicacao_id,
    DROP COLUMN IF EXISTS aprendiz_id,
    DROP COLUMN IF EXISTS descricao;

ALTER TABLE weg_selection.alocacao               DROP COLUMN IF EXISTS observacao;
ALTER TABLE weg_selection.usuario                DROP COLUMN IF EXISTS telefone;
ALTER TABLE weg_selection.oportunidade_coordenador DROP COLUMN IF EXISTS atribuido_em;

COMMIT;
