-- Roda depois da restauração do backup (01-restaurar-backup.sh), só na primeira subida.
-- Ajusta o que o backup não traz ou traz errado em relação às entidades atuais.

-- Coluna criada depois do backup (Aprendiz.indicado). O Hibernate não consegue criá-la
-- como NOT NULL numa tabela com linhas, então ela nasce aqui com valor padrão.
ALTER TABLE weg_selection.aprendiz
    ADD COLUMN IF NOT EXISTS indicado boolean NOT NULL DEFAULT false;

-- O backup guarda valores de enum antigos; o código atual só conhece os novos
-- (divergência B-07/NC-12: a spec ainda fala em MANHA_TARDE/TARDE_NOITE).
ALTER TABLE weg_selection.turma DROP CONSTRAINT IF EXISTS chk_turma_turno;
ALTER TABLE weg_selection.turma DROP CONSTRAINT IF EXISTS ck_turma_turno;
UPDATE weg_selection.turma SET turno = 'PRIMEIRO_TURNO' WHERE turno = 'MANHA_TARDE';
UPDATE weg_selection.turma SET turno = 'SEGUNDO_TURNO'  WHERE turno = 'TARDE_NOITE';
ALTER TABLE weg_selection.turma ADD CONSTRAINT ck_turma_turno
    CHECK (turno IS NULL OR turno IN ('PRIMEIRO_TURNO', 'SEGUNDO_TURNO'));
UPDATE weg_selection.oportunidade SET turno = 'PRIMEIRO_TURNO' WHERE turno = 'Matutino';
UPDATE weg_selection.oportunidade SET turno = 'SEGUNDO_TURNO'  WHERE turno = 'Vespertino';
-- Registro de teste gravado pelo Swagger com os valores literais "string".
UPDATE weg_selection.oportunidade SET turno = 'HORARIO_NORMAL' WHERE turno = 'string';
UPDATE weg_selection.oportunidade SET status = 'FINALIZADA'    WHERE status = 'string';

-- Coluna removida da entidade Oportunidade, mas ainda obrigatória no backup.
ALTER TABLE weg_selection.oportunidade ALTER COLUMN perfil_pesos DROP NOT NULL;

-- No banco de origem esta FK apontava para public.aprendiz, que não existe.
DO $$
BEGIN
    ALTER TABLE weg_selection.aprendiz_materia
        DROP CONSTRAINT IF EXISTS fk_aprendiz_materia_aprendiz;
    ALTER TABLE weg_selection.aprendiz_materia
        ADD CONSTRAINT fk_aprendiz_materia_aprendiz
        FOREIGN KEY (aprendiz_id) REFERENCES weg_selection.aprendiz (id) ON DELETE CASCADE;
EXCEPTION WHEN others THEN
    RAISE NOTICE 'FK fk_aprendiz_materia_aprendiz não recriada: %', SQLERRM;
END $$;

-- Responsável pela vaga na fábrica (gestor da área), spec 003 seção 5.
-- Mesmo conteúdo de docs/sql/oportunidade_responsavel.sql.
ALTER TABLE weg_selection.oportunidade
    ADD COLUMN IF NOT EXISTS responsavel_nome VARCHAR(150),
    ADD COLUMN IF NOT EXISTS responsavel_email VARCHAR(254);
