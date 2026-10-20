-- ============================================================================
-- V2 — Coluna turma.turno
-- Adiciona o turno da turma (opcional), restrito aos valores previstos na spec:
-- MANHA_TARDE ou TARDE_NOITE.
-- Atende RF04-A13 e a seção 4 (Dados) de specs/001-aprendizes-e-turmas.
-- ============================================================================

ALTER TABLE weg_selection.turma
    ADD COLUMN IF NOT EXISTS turno varchar(20);

ALTER TABLE weg_selection.turma
    DROP CONSTRAINT IF EXISTS chk_turma_turno;

ALTER TABLE weg_selection.turma
    ADD CONSTRAINT chk_turma_turno
    CHECK (turno IS NULL OR turno IN ('MANHA_TARDE', 'TARDE_NOITE'));
