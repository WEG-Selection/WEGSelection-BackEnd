-- Restrições de unicidade que garantem as regras da spec 005 no banco, mesmo quando duas
-- requisições simultâneas passam pela verificação do serviço (NC-04 e NC-05).
--
-- Roda sozinho na primeira subida do docker/docker-compose.backend.yml. No Neon, execute
-- este arquivo uma vez pelo SQL Editor (os comandos são idempotentes). Antes, confira se
-- já existem duplicatas com as consultas comentadas no fim do arquivo; o índice não é
-- criado enquanto houver.

-- RF14-A3 / constituição regra 5: uma indicação ativa (não RETIRADA) por aprendiz e oportunidade.
CREATE UNIQUE INDEX IF NOT EXISTS ux_indicacao_ativa
    ON weg_selection.indicacao (oportunidade_id, aprendiz_id)
    WHERE status <> 'RETIRADA';

-- RF17-A1: uma alocação por indicação.
DO $$
BEGIN
    ALTER TABLE weg_selection.alocacao
        ADD CONSTRAINT uk_alocacao_indicacao UNIQUE (indicacao_id);
EXCEPTION WHEN duplicate_object OR duplicate_table THEN
    RAISE NOTICE 'uk_alocacao_indicacao já existe';
END $$;

-- Duplicatas que impedem a criação (devem voltar vazias):
-- SELECT oportunidade_id, aprendiz_id, count(*) FROM weg_selection.indicacao
--  WHERE status <> 'RETIRADA' GROUP BY 1, 2 HAVING count(*) > 1;
-- SELECT indicacao_id, count(*) FROM weg_selection.alocacao GROUP BY 1 HAVING count(*) > 1;
