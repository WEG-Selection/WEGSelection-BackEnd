-- Responsável pela vaga na fábrica (gestor da área), seção 5 de specs/003-oportunidades-e-requisitos.
-- Aplicar manualmente no schema weg_selection ANTES de subir o back com estes campos
-- (o JPA usa ddl-auto=validate). Colunas opcionais: não quebram versões anteriores do back.
ALTER TABLE weg_selection.oportunidade
    ADD COLUMN IF NOT EXISTS responsavel_nome VARCHAR(150),
    ADD COLUMN IF NOT EXISTS responsavel_email VARCHAR(254);
