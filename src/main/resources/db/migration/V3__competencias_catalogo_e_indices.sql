-- ============================================================================
-- V3 — Catálogo de competências e índices de conversa (spec 002)
--
-- A tabela competencia_tag já existe (V1). Esta migração:
--   1. carrega o catálogo inicial de competências (dado de referência mantido
--      pelo time; não há endpoint de cadastro) — RF05-A9;
--   2. cria o índice GIN de busca por palavra-chave em português no texto da
--      conversa — spec 002, seção 5 (usado pela busca de evidências do
--      matching, spec 004);
--   3. cria os índices de apoio da listagem paginada de conversas
--      (RF06-A1).
--
-- Não altera nem recria tabelas: conversa, competencia_tag e conversa_tag
-- permanecem como definidas na V1.
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 1. Catálogo inicial de competências (RF05-A9).
-- Os sinônimos alimentam a busca por palavra-chave do matching (spec 004);
-- o catálogo é fixo e só o time o mantém.
-- ---------------------------------------------------------------------------
INSERT INTO weg_selection.competencia_tag (nome, sinonimos, ativo) VALUES
    ('Comunicativo',      ARRAY['comunicacao', 'comunicativo', 'comunicativa', 'comunicador', 'expressao', 'dialogo', 'fala'], true),
    ('Proativo',          ARRAY['proativo', 'proatividade', 'iniciativa', 'autonomia', 'propor'], true),
    ('Lideranca',         ARRAY['lideranca', 'lider', 'liderar', 'lidera', 'chefia'], true),
    ('Responsavel',       ARRAY['responsavel', 'responsabilidade', 'comprometido', 'comprometimento', 'consistente'], true),
    ('Trabalho em Equipe',ARRAY['equipe', 'trabalho em equipe', 'colaboracao', 'colaborar', 'cooperacao'], true),
    ('Criativo',          ARRAY['criativo', 'criatividade', 'criacao', 'ideia', 'inovacao'], true),
    ('Resiliente',        ARRAY['resiliente', 'resiliencia', 'persistencia', 'adaptacao'], true),
    ('Analitico',         ARRAY['analitico', 'analise', 'raciocinio', 'critico', 'logica'], true),
    ('Organizado',        ARRAY['organizado', 'organizacao', 'planejamento', 'metodo', 'planejar'], true),
    ('Autonomo',          ARRAY['autonomo', 'autonomia', 'independencia', 'proatividade'], true),
    ('Pontual',           ARRAY['pontual', 'assiduidade', 'presenca', 'compromisso'], true),
    ('Flexivel',          ARRAY['flexivel', 'flexibilidade', 'adaptabilidade', 'disponibilidade'], true);

-- ---------------------------------------------------------------------------
-- 2. Índice GIN da busca por palavra-chave (spec 002, seção 5).
-- to_tsvector(regconfig, text) é imutável, então o índice é válido.
-- ---------------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS ix_conversa_conteudo_tsvector
    ON weg_selection.conversa
    USING GIN (to_tsvector('portuguese', conteudo));

-- ---------------------------------------------------------------------------
-- 3. Índices da listagem paginada de conversas (RF06-A1).
-- ---------------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS ix_conversa_aprendiz_data
    ON weg_selection.conversa (aprendiz_id, data_conversa DESC);

CREATE INDEX IF NOT EXISTS ix_conversa_tag_competencia
    ON weg_selection.conversa_tag (competencia_id);
