-- =============================================================================
-- Ambiente de DESENVOLVIMENTO (docker/docker-compose.dev.yml) - roda só no banco
-- local, depois da restauração do backup (01) e dos ajustes (02-04). Nunca no Neon.
--
-- 1. Os usuários viram fictícios (nome e e-mail por perfil) e todos entram com a
--    senha de demonstração Dev@2026 (a mesma do DEV_ADMIN_PASSWORD do .env.dev).
-- 2. Responsáveis de vaga, fotos e códigos/tokens antigos são limpos.
-- Os aprendizes e as conversas do backup já são fictícios.
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- E-mails e nomes fictícios por perfil. Coordenadores são sempre numerados
-- (coordenador1@weg.dev, coordenador2@weg.dev...). Nos outros perfis o primeiro fica sem
-- número (autor@weg.dev, gestao@weg.dev) e os seguintes ganham 2, 3... (autor2@weg.dev),
-- para o login de exemplo valer em qualquer backup, tenha ele um ou vários usuários.
-- O administrador continua admin.dev@weg.net (o perfil dev do Spring cuida dele).
WITH numerados AS (
    SELECT id, role,
           row_number() OVER (PARTITION BY role ORDER BY id) AS n
    FROM weg_selection.usuario
    WHERE email <> 'admin.dev@weg.net'
)
UPDATE weg_selection.usuario u
SET email = CASE n.role
                WHEN 'COORDENADOR'    THEN 'coordenador'
                WHEN 'AUTOR_PROCESSO' THEN 'autor'
                WHEN 'GESTAO_CTW'     THEN 'gestao'
                ELSE 'admin'
            END || CASE WHEN n.role = 'COORDENADOR' OR n.n > 1 THEN n.n::text ELSE '' END || '@weg.dev',
    nome  = CASE n.role
                WHEN 'COORDENADOR'    THEN 'Coordenador(a) Fictício(a) '
                WHEN 'AUTOR_PROCESSO' THEN 'Autor(a) do Processo Fictício(a) '
                WHEN 'GESTAO_CTW'     THEN 'Gestão CTW Fictícia '
                ELSE 'Administrador(a) Fictício(a) '
            END || n.n
FROM numerados n
WHERE u.id = n.id;

-- Mesma senha para todos (o hash bcrypt é aceito pelo Spring Security).
UPDATE weg_selection.usuario
SET senha_hash = crypt('Dev@2026', gen_salt('bf', 10)),
    ativo      = true;

-- Colunas mais novas que o backup podem não existir ainda (a API cria depois): cada
-- passo abaixo é pulado sem erro quando a coluna não está lá.
DO $$
BEGIN
    UPDATE weg_selection.usuario SET foto_url = NULL;
EXCEPTION WHEN undefined_column THEN NULL;
END $$;

-- Responsável da vaga (gestor da fábrica) fictício.
DO $$
BEGIN
    UPDATE weg_selection.oportunidade
    SET responsavel_nome  = CASE WHEN responsavel_nome  IS NULL THEN NULL ELSE 'Gestor da Fábrica Fictício' END,
        responsavel_email = CASE WHEN responsavel_email IS NULL THEN NULL ELSE 'gestor.fabrica@weg.dev' END;
EXCEPTION WHEN undefined_column THEN NULL;
END $$;

-- Nada de códigos de recuperação nem tokens revogados vindos de outro ambiente.
DO $$
BEGIN
    DELETE FROM weg_selection.recuperacao_senha;
EXCEPTION WHEN undefined_table THEN NULL;
END $$;
DO $$
BEGIN
    DELETE FROM weg_selection.token_revogado;
EXCEPTION WHEN undefined_table THEN NULL;
END $$;
