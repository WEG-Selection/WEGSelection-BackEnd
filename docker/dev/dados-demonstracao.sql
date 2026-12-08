-- =============================================================================
-- DADOS DE DEMONSTRAÇÃO: completa o banco LOCAL para a apresentação mostrar todas as
-- funcionalidades. Nunca rode no Neon.
--
-- Roda sozinho:
--   - ambiente de desenvolvimento (docker/docker-compose.dev.yml): na criação do banco e,
--     num banco que já existia, pelo iniciar.cmd;
--   - pacote da apresentação (INICIAR-SEM-INTERNET.cmd): do mesmo jeito.
-- Roda uma vez só por banco: no fim grava a marca "dados-demonstracao v1" no comentário do
-- schema; se a marca já estiver lá, sai sem mudar nada. Tudo numa transação.
--
-- O que faz (tudo fictício e sem ids fixos: as linhas são achadas por código, título e nome):
--   1. Disciplinas que faltavam no curso de Desenvolvimento de Sistemas.
--   2. Turmas novas: MI-78 (ativa, 15 aprendizes), MA-78 (planejada) e ME-75 (finalizada).
--   3. Datas relativas a hoje: turmas que terminavam agora vão para daqui a 90 dias
--      (aprendizes elegíveis para indicação) e as vagas abertas ganham prazo futuro
--      (sem isso o ranking de candidatos não aparece).
--   4. Notas por matéria para todos os aprendizes (base do matching e do boletim).
--   5. Requisitos técnicos e comportamentais nas vagas abertas, conforme a área da vaga,
--      e três vagas novas (química, elétrica e uma cancelada).
--   6. Conversas e áreas de interesse dos aprendizes novos.
--   7. Processo seletivo coerente: corrige status que não batiam (entrevista x indicação
--      x alocação) e cria exemplos de cada etapa (entrevista agendada, reprovada, retirada).
--   8. Histórico do processo para tudo o que existe.
-- =============================================================================

SELECT coalesce(obj_description('weg_selection'::regnamespace, 'pg_namespace') = 'dados-demonstracao v1', false) AS ja_aplicado \gset
\if :ja_aplicado
\echo '[dados-demonstracao] Ja aplicado neste banco: nada a fazer.'
\quit
\endif

BEGIN;

-- Nome sem acento, minúsculo e só com letras e números (igual ao TextoNormalizado do Java).
CREATE OR REPLACE FUNCTION pg_temp.norm(t text) RETURNS text LANGUAGE sql IMMUTABLE AS $$
  SELECT btrim(regexp_replace(lower(translate(coalesce(t, ''),
      'ÁÀÂÃÄáàâãäÉÈÊËéèêëÍÌÎÏíìîïÓÒÔÕÖóòôõöÚÙÛÜúùûüÇçÑñ',
      'AAAAAaaaaaEEEEeeeeIIIIiiiiOOOOOoooooUUUUuuuuCcNn')), '[^a-z0-9]+', ' ', 'g'))
$$;

-- Número pseudoaleatório estável (0 a 999) a partir de um texto: as notas saem iguais em
-- qualquer computador.
CREATE OR REPLACE FUNCTION pg_temp.sorteio(t text) RETURNS int LANGUAGE sql IMMUTABLE AS $$
  SELECT (('x' || substr(md5(t), 1, 6))::bit(24)::int % 1000)
$$;

-- Matérias do enum Materia.java (a nota é gravada pelo nome do enum).
CREATE TEMP TABLE materia_enum (materia text PRIMARY KEY, nome text NOT NULL) ON COMMIT DROP;
INSERT INTO materia_enum VALUES
    ('INTRODUCAO_TIC', 'Introdução a Tecnologia da Informação e Comunicação'),
    ('IMPLANTACAO_BANCO_DADOS', 'Implantação de Banco de Dados'),
    ('ARQUITETURA_HARDWARE_SOFTWARE', 'Arquitetura de Hardware e Software'),
    ('LOGICA_PARADIGMAS', 'Lógica e Paradigmas com Multiprocessamento'),
    ('LOGICA_PROGRAMACAO', 'Lógica de Programação'),
    ('FUNDAMENTOS_DEV_SOFTWARE', 'Fundamentos do Desenvolvimento de Software'),
    ('METODOLOGIAS_AGEIS', 'Metodologias Ágeis e Versionamento'),
    ('PROGRAMACAO_FRONT_END', 'Programação Front-End'),
    ('PROGRAMACAO_BACK_END', 'Programação Back-End'),
    ('PROGRAMACAO_MOBILE', 'Programação de Aplicativos Mobile'),
    ('DESENVOLVIMENTO_INTERFACES_VISUALIZACAO', 'Desenvolvimento de Interfaces para Visualização de Dados'),
    ('DESENVOLVIMENTO_INTERFACES_SOFTWARE_INDUSTRIAL', 'Desenvolvimento de Interfaces de Softwares em Aplicações Industriais'),
    ('PROTOTIPACAO_INTERFACES', 'Prototipação de Interfaces de Sistemas'),
    ('ANALISE_MODELAGEM_SISTEMAS', 'Análise e Modelagem de Sistemas'),
    ('ARQUITETURA_SISTEMAS', 'Arquitetura de Sistemas'),
    ('IMPLANTACAO_SISTEMAS', 'Implantação de Sistemas'),
    ('MANUTENCAO_SISTEMAS', 'Manutenção de Sistemas'),
    ('APLICACOES_SERVICOS_NUVEM', 'Aplicações de Serviços em Nuvem'),
    ('COMPUTACAO_NUVEM', 'Computação em Nuvem'),
    ('BOAS_PRATICAS_DEV', 'Boas Práticas em Desenvolvimento, Modelagem e Testes de Sistemas'),
    ('CIENCIA_DADOS', 'Ciência de Dados'),
    ('TRATAMENTO_DADOS_BIG_DATA', 'Tratamento de Dados e Big Data para Integração de Sistemas Industriais'),
    ('GOVERNANCA_DADOS_WEG', 'Processos de Governança de Dados WEG'),
    ('TECNOLOGIAS_SEGURANCA_INFORMACAO', 'Tecnologias da Segurança da Informação'),
    ('IMPLEMENTACAO_SOFTWARE_GERENCIAMENTO', 'Implementação de Software de Gerenciamento'),
    ('FUNDAMENTOS_UI_UX', 'Fundamentos de UI / UX'),
    ('ARQUITETURA_REDES', 'Arquitetura de Redes'),
    ('SERVICOS_REDES', 'Serviços de Redes'),
    ('FUNDAMENTOS_REDES_COMUNICACAO', 'Fundamentos de Redes de Comunicação'),
    ('REDES_COMUNICACAO_SUPERVISORIOS', 'Redes de Comunicação e Sistemas Supervisórios'),
    ('REDES_COMUNICACAO_INDUSTRIAL', 'Redes de Comunicação Industrial'),
    ('COMUNICACAO_INFORMATECA_APLICADA', 'Comunicação e Informática Aplicada'),
    ('DISPOSITIVOS_ELETRONICOS_ANALOGICOS_POTENCIA', 'Dispositivos Eletrônicos Analógicos e de Potência'),
    ('MONTAGEM_INSTALACAO_SISTEMAS_ELETRONICOS', 'Montagem e Instalação de Sistemas Eletrônicos'),
    ('PROGRAMACAO_DISPOSITIVOS_ELETRONICOS', 'Programação de Dispositivos Eletrônicos'),
    ('PROJETOS_SISTEMAS_ELETRONICOS', 'Projetos de Sistemas Eletrônicos'),
    ('SISTEMAS_ELETRONICOS_DIGITAIS', 'Sistemas Eletrônicos Digitais'),
    ('ELETRONICA_SISTEMAS_AUTOMACAO_TI', 'Eletrônica Aplicada à Sistemas de Automação e TI'),
    ('CIRCUITO_IMPRESSO', 'Desenvolvimento de Placa de Circuito Impresso'),
    ('SISTEMAS_EMBARCADOS_MICROCONTROLADOS', 'Sistemas Embarcados e Microcontrolados'),
    ('CLP', 'Controladores Lógicos Programáveis'),
    ('INTERFACES_AUTOMACAO', 'Interfaces para Sistemas de Automação'),
    ('CELULAS_ROBOTIZADAS', 'Programação de Células Robotizadas'),
    ('AUTOMACAO_INDUSTRIAL', 'Automação Industrial'),
    ('PROJETO_SISTEMAS_AUTOMATIZADOS_SEGURANCA', 'Projeto de Sistemas Automatizados e Segurança'),
    ('CYBERSISTEMAS_AUTOMACAO', 'Conectividade e de Cybersistemas para Automação'),
    ('PROJETOS_INTEGRACAO_CYBERSISTEMAS', 'Projetos de Integração de Cybersistemas para Automação'),
    ('IOT_CONECTIVIDADE', 'IoT e Conectividade'),
    ('PROGRAMACAO_IOT', 'Programação IoT'),
    ('PROGRAMACAO_COLETA_DADOS', 'Programação para Coleta de Dados em Automação'),
    ('INTEGRACAO_SENSORES_DISPOSITIVOS', 'Integração de Sensores e Dispositivos de Automação'),
    ('IA_ANALISE_DADOS_INDUSTRIAIS', 'Inteligência Artificial e Ferramentas para Análise de Dados em Sistemas Industriais'),
    ('INTERCONEXAO_SISTEMAS_AUTOMACAO_TI', 'Interconexão em Sistemas de Automação e TI'),
    ('MANUTENCAO_SISTEMAS_AUTOMACAO_TI', 'Manutenção de Sistemas de Automação e TI'),
    ('GESTAO_PROJETOS_AUTOMACAO_TI', 'Gestão de Projetos de Automação e TI'),
    ('REALIDADE_VIRTUAL_SIMULACAO', 'Realidade Virtual aplicada à Simulação Industrial'),
    ('REALIDADE_AUMENTADA_VIRTUAL', 'Realidade Aumentada/Virtual'),
    ('SISTEMAS_ARMAZENAMENTO_DADOS_AUTOMACAO', 'Sistemas de Armazenamento de Dados para Automação'),
    ('MANUFATURA_ADITIVA', 'Manufatura Aditiva'),
    ('FUNDAMENTOS_ELETRICIDADE', 'Fundamentos de Eletricidade'),
    ('FUNDAMENTOS_SISTEMAS_ELETRICOS', 'Fundamentos de Sistemas Elétricos'),
    ('ELETROELETRONICA_CORRENTE_ALTERNADA', 'Fundamentos da Eletroeletrônica em Corrente Alternada'),
    ('ELETROELETRONICA_CORRENTE_CONTINUA', 'Fundamentos da Eletroeletrônica em Corrente Contínua'),
    ('ELETROELETRONICA_APLICADA', 'Fundamentos da Eletroeletrônica Aplicada'),
    ('ACIONAMENTOS_INDUSTRIAS', 'Acionamentos Industriais'),
    ('ACIONAMENTOS_ELETRICOS_INDUSTRIAIS', 'Acionamentos Elétricos Industriais'),
    ('INSTALACAO_MANUTENCAO_ELETRICA_PREDIAL', 'Instalação e Manutenção Elétrica Predial'),
    ('MANUTENCAO_ELETRICA_INDUSTRIAL', 'Manutenção Elétrica Industrial'),
    ('PROJETOS_ELETRICOS_INDUSTRIAIS', 'Projetos Elétricos Industriais'),
    ('PROJETOS_ELETRICOS_PREDIAIS', 'Projetos Elétricos Prediais'),
    ('PROJETOS_INSTALACOES_ELETRICAS_POTENCIA', 'Projetos de Instalações Elétricas de Potência'),
    ('INSTALACAO_SISTEMAS_ELETRICOS_POTENCIA', 'Instalação de Sistemas Elétricos de Potência'),
    ('OPERACAO_SISTEMAS_ELETRICOS_POTENCIA', 'Operação de Sistemas Elétricos de Potência'),
    ('INTEGRACAO_SISTEMAS_ELETRICOS_AUTOMATIZADOS', 'Integração de Sistemas Elétricos Automatizados'),
    ('INTEGRACAO_SISTEMAS_ENERGIAS_RENOVAVEIS', 'Integração de Sistemas Energias Renováveis'),
    ('MONTAGEM_MAQUINAS_ELETRICAS', 'Montagem de Máquinas Elétricas'),
    ('MONTAGEM_TRANSFORMADORES_MOTORES', 'Montagem de Transformadores e Motores de Indústria'),
    ('BOBINAGEM_AUTOMATIZADA', 'Processos de Bobinagem Automatizados'),
    ('ESTATORES_BOBINADOS_BAIXA', 'Processos de Fabricação de Estatores Bobinados de Baixa'),
    ('ESTATORES_BOBINADOS_MEDIA', 'Fabricação de Estatores Bobinados de Média'),
    ('TECNOLOGIA_BOBINAGEM', 'Tecnologia dos Processos de Bobinagem'),
    ('EFICIENCIA_ENERGETICA', 'Eficiência Energética'),
    ('ANALISES_INSTRUMENTAIS', 'Análises Instrumentais'),
    ('ANALISES_MICROBIOLOGICAS', 'Análises Microbiológicas'),
    ('CONTROLE_PROCESSOS_LABORATORIAIS', 'Controle dos Processos Industriais e Laboratoriais'),
    ('METODOS_ANALITICOS', 'Desenvolvimento de Métodos Analíticos, Produtos e Processos'),
    ('FUNDAMENTOS_TECNICAS_LABORATORIAIS', 'Fundamentos das Técnicas Laboratoriais'),
    ('FUNDAMENTOS_BIOQUIMICA_MICROBIOLOGIA', 'Fundamentos de Bioquímica e Microbiologia'),
    ('FUNDAMENTOS_PROCESSOS_QUIMICOS_INDUSTRIAIS', 'Fundamentos de Processos Químicos Industriais'),
    ('FUNDAMENTOS_QUIMICA_GERAL_INORGANICA', 'Fundamentos de Química Geral e Inorgânica'),
    ('FUNDAMENTOS_QUIMICA_ORGANICA', 'Fundamentos de Química Orgânica'),
    ('FISICO_QUIMICA_APLICADA', 'Físico-química Aplicada'),
    ('OPERACAO_PROCESSOS_INDUSTRIAIS', 'Operação de Processos Industriais'),
    ('OPERACOES_UNITARIAS_LABORATORIAIS', 'Operações Unitárias Laboratoriais'),
    ('FABRICACAO_RESINAS_VERNIZES', 'Processos de Fabricação de Resinas e Vernizes'),
    ('FABRICACAO_TINTAS_LIQUIDAS', 'Processos de Fabricação de Tintas Líquidas'),
    ('FABRICACAO_TINTAS_PO', 'Processos de Fabricação de Tintas em Pó'),
    ('QUIMICA_ANALITICA', 'Química Analítica'),
    ('QUIMICA_ORGANICA_EXPERIMENTAL', 'Química Orgânica Experimental'),
    ('TRATAMENTO_AGUAS_EFLUENTES', 'Tratamento de Águas e Efluentes e Controle de Emissões'),
    ('FUNDAMENTOS_MECANICA', 'Fundamentos de Mecânica'),
    ('FUNDAMENTOS_MATEMATICA_FISICA', 'Fundamentos de Matemática e Física'),
    ('DESENHO_TECNICO_MECANICO', 'Desenho Técnico Mecânico'),
    ('DESENHO_TECNICO_ELETRO', 'Desenho Técnico Elétrico'),
    ('DESENHO_TECNICO_PROJETOS_ELETRICOS', 'Desenho Técnico Aplicado a Projetos Elétricos'),
    ('FUNDAMENTOS_METROLOGIA_DESENHO_TECNICO', 'Fundamentos da Metrologia e Desenho Técnico'),
    ('SISTEMAS_MANUFATURA_WMS', 'Fundamentos de Sistemas de Manufatura - WMS'),
    ('INTRODUCAO_QUALIDADE_PRODUTIVIDADE', 'Introdução a Qualidade e Produtividade'),
    ('SUSTENTABILIDADE_PROCESSOS', 'Sustentabilidade nos Processos Industriais'),
    ('GESTAO_OPERACIONAL_INTEGRADA', 'Gestão Operacional Integrada'),
    ('INTRODUCAO_DESENVOLVIMENTO_PROJETOS', 'Introdução ao Desenvolvimento de Projetos'),
    ('MODELAGEM_PROJETOS_INOVACAO', 'Modelagem de Projetos de Inovação'),
    ('PROTOTIPAGEM_NEGOCIOS_INOVADORES', 'Prototipagem de Negócios Inovadores'),
    ('IMPLEMENTACAO_NEGOCIOS_INOVADORES', 'Implementação de Negócios Inovadores'),
    ('CRIATIVIDADE_IDEACAO_PROJETOS_INOVACAO', 'Criatividade e Ideação em Projetos de Inovação'),
    ('PESQUISAS_APLICACAO_PRODUTOS_SERVICOS', 'Pesquisas e Aplicação de Produtos e Serviços'),
    ('APRIMORAMENTO_PROFISSIONAL', 'Aprimoramento Profissional'),
    ('DESENVOLVIMENTO_SOCIOPROFISSIONAL', 'Desenvolvimento Socioprofissional'),
    ('INGLES_TECNICO', 'Inglês Técnico'),
    ('FUNDAMENTOS_MATEMATICA', 'Fundamentos da Matemática'),
    ('PROCESSOS_PRODUTOS_WEG', 'Processos e Produtos WEG'),
    ('SAUDE_SEGURANCA_TRABALHO', 'Saúde e Segurança no Trabalho'),
    ('FUNDAMENTOS_ESG', 'Fundamentos de ESG - Ambiental, Social e Governança');

-- Usuários de referência (achados pelo perfil, não pelo id).
CREATE TEMP TABLE ref ON COMMIT DROP AS
SELECT (SELECT id FROM weg_selection.usuario WHERE role = 'AUTOR_PROCESSO' AND ativo ORDER BY id LIMIT 1) AS autor_id,
       (SELECT id FROM weg_selection.usuario WHERE role = 'GESTAO_CTW' AND ativo ORDER BY id LIMIT 1)     AS gestao_id,
       (SELECT id FROM weg_selection.usuario WHERE role = 'ADMINISTRADOR' AND ativo ORDER BY id LIMIT 1)  AS admin_id;
UPDATE ref SET autor_id = coalesce(autor_id, admin_id), gestao_id = coalesce(gestao_id, admin_id);

-- -----------------------------------------------------------------------------
-- 1. Disciplinas do curso de Desenvolvimento de Sistemas (o backup só tinha 3)
-- -----------------------------------------------------------------------------
INSERT INTO weg_selection.disciplina (nome, curso_id)
SELECT m.nome, c.id
FROM weg_selection.curso c
CROSS JOIN materia_enum m
WHERE pg_temp.norm(c.nome) = 'desenvolvimento de sistemas'
  AND m.materia IN ('INTRODUCAO_TIC', 'LOGICA_PROGRAMACAO', 'ARQUITETURA_HARDWARE_SOFTWARE',
                    'FUNDAMENTOS_DEV_SOFTWARE', 'METODOLOGIAS_AGEIS', 'PROGRAMACAO_MOBILE',
                    'ANALISE_MODELAGEM_SISTEMAS', 'BOAS_PRATICAS_DEV', 'CIENCIA_DADOS', 'COMPUTACAO_NUVEM',
                    'TECNOLOGIAS_SEGURANCA_INFORMACAO', 'FUNDAMENTOS_UI_UX', 'FUNDAMENTOS_REDES_COMUNICACAO',
                    'INGLES_TECNICO', 'DESENVOLVIMENTO_SOCIOPROFISSIONAL', 'PROCESSOS_PRODUTOS_WEG',
                    'SAUDE_SEGURANCA_TRABALHO')
  AND NOT EXISTS (SELECT 1 FROM weg_selection.disciplina d
                  WHERE d.curso_id = c.id AND pg_temp.norm(d.nome) = pg_temp.norm(m.nome));

-- -----------------------------------------------------------------------------
-- 2. Turmas novas (copiam curso, unidade, coordenador e gestor de uma turma parecida)
-- -----------------------------------------------------------------------------
INSERT INTO weg_selection.turma (codigo, ano, curso_id, unidade_id, coordenador_id, gestor_id,
                                 data_inicio, data_fim, status, turno)
SELECT n.codigo, n.ano, b.curso_id, b.unidade_id, b.coordenador_id, b.gestor_id, n.inicio, n.fim, n.status, n.turno
FROM (VALUES
        ('MI-78', 'MI-77', extract(year FROM CURRENT_DATE)::int,     CURRENT_DATE - 300, CURRENT_DATE + 100, 'ATIVA',      'PRIMEIRO_TURNO'),
        ('MA-78', 'MA-77', extract(year FROM CURRENT_DATE)::int + 1, CURRENT_DATE + 60,  CURRENT_DATE + 760, 'PLANEJADA',  'SEGUNDO_TURNO'),
        ('ME-75', 'ME-76', extract(year FROM CURRENT_DATE)::int - 2, CURRENT_DATE - 760, CURRENT_DATE - 60,  'FINALIZADA', 'PRIMEIRO_TURNO')
     ) AS n(codigo, base, ano, inicio, fim, status, turno)
JOIN weg_selection.turma b ON b.codigo = n.base
WHERE NOT EXISTS (SELECT 1 FROM weg_selection.turma t WHERE t.codigo = n.codigo);

-- Aprendizes fictícios das turmas novas (CPF válido, e-mail em @exemplo.test).
INSERT INTO weg_selection.aprendiz (nome_completo, cpf, data_nascimento, email, telefone, endereco, matricula,
                                    turma_id, modulo_atual, media_global, frequencia_percentual, status,
                                    data_inicio_curso, data_fim_curso, criado_em, atualizado_em, indicado)
SELECT n.nome, n.cpf, n.nascimento, n.email, n.telefone, 'Jaraguá do Sul - SC', n.matricula,
       t.id, n.modulo, n.media, n.frequencia, n.status, t.data_inicio, t.data_fim, now(), now(), false
FROM (VALUES
    ('Ana Beatriz Albuquerque Fontana', '39986987954', DATE '2008-09-21', 'ana.fontana.d01@exemplo.test', '(47) 99761-2681', 'D0001', 'MI-78', 'Lógica de Programação', 6.61, 90.79, 'ATIVO'),
    ('Bruno Hornburg Ilg', '70753645530', DATE '2008-02-04', 'bruno.ilg.d02@exemplo.test', '(47) 98588-2606', 'D0002', 'MI-78', 'Programação Back-End', 7.7, 82.04, 'ATIVO'),
    ('Camila Ohde Lemke', '18844729407', DATE '2008-09-21', 'camila.lemke.d03@exemplo.test', '(47) 98156-6577', 'D0003', 'MI-78', 'Programação Front-End', 8.94, 99.49, 'ATIVO'),
    ('Diego Albuquerque Ohde', '69871689705', DATE '2008-06-15', 'diego.ohde.d04@exemplo.test', '(47) 98864-2485', 'D0004', 'MI-78', 'Lógica de Programação', 6.28, 94.44, 'ATIVO'),
    ('Eduarda Hornburg Rosa', '88093208160', DATE '2008-07-19', 'eduarda.rosa.d05@exemplo.test', '(47) 99896-8851', 'D0005', 'MI-78', 'Programação Back-End', 7.55, 91.18, 'ATIVO'),
    ('Felipe Ohde Volkmann', '17784864876', DATE '2008-03-16', 'felipe.volkmann.d06@exemplo.test', '(47) 99811-4750', 'D0006', 'MI-78', 'Programação Front-End', 8.64, 89.51, 'ATIVO'),
    ('Gabriela Albuquerque Correia', '63440029727', DATE '2008-08-26', 'gabriela.correia.d07@exemplo.test', '(47) 99811-7585', 'D0007', 'MI-78', 'Lógica de Programação', 8.92, 90.78, 'ATIVO'),
    ('Henrique Hornburg Fontana', '78768045786', DATE '2008-06-07', 'henrique.fontana.d08@exemplo.test', '(47) 98532-8955', 'D0008', 'MI-78', 'Programação Back-End', 8.93, 98.22, 'ATIVO'),
    ('Isabela Ohde Ilg', '47267147593', DATE '2008-12-23', 'isabela.ilg.d09@exemplo.test', '(47) 99607-9440', 'D0009', 'MI-78', 'Programação Front-End', 9.32, 83.72, 'ATIVO'),
    ('João Pedro Albuquerque Lemke', '10798193395', DATE '2008-07-05', 'joao.lemke.d10@exemplo.test', '(47) 98920-1229', 'D0010', 'MI-78', 'Lógica de Programação', 6.53, 95.08, 'ATIVO'),
    ('Larissa Hornburg Ohde', '20599728337', DATE '2008-09-09', 'larissa.ohde.d11@exemplo.test', '(47) 99369-6853', 'D0011', 'MI-78', 'Programação Back-End', 6.61, 82.78, 'ATIVO'),
    ('Mateus Ohde Rosa', '16229486610', DATE '2008-10-23', 'mateus.rosa.d12@exemplo.test', '(47) 99033-5762', 'D0012', 'MI-78', 'Programação Front-End', 7.81, 84.3, 'ATIVO'),
    ('Natália Albuquerque Volkmann', '61055008748', DATE '2008-04-13', 'natalia.volkmann.d13@exemplo.test', '(47) 98028-2738', 'D0013', 'MI-78', 'Lógica de Programação', 8.95, 91.1, 'ATIVO'),
    ('Otávio Hornburg Correia', '99229836990', DATE '2008-06-04', 'otavio.correia.d14@exemplo.test', '(47) 99019-8644', 'D0014', 'MI-78', 'Programação Back-End', 7.31, 87.31, 'ATIVO'),
    ('Paula Ohde Fontana', '60320807304', DATE '2008-11-23', 'paula.fontana.d15@exemplo.test', '(47) 98142-9967', 'D0015', 'MI-78', 'Programação Front-End', 7.34, 92.47, 'ATIVO'),
    ('Rafael Albuquerque Ilg', '38222646877', DATE '2006-01-05', 'rafael.ilg.d16@exemplo.test', '(47) 99322-9682', 'D0016', 'ME-75', 'Curso concluído', 7.85, 93.88, 'INATIVO'),
    ('Sofia Hornburg Lemke', '47764725897', DATE '2006-05-06', 'sofia.lemke.d17@exemplo.test', '(47) 98704-3862', 'D0017', 'ME-75', 'Curso concluído', 7.61, 83.38, 'INATIVO'),
    ('Thiago Ohde Ohde', '33017568245', DATE '2006-09-26', 'thiago.ohde.d18@exemplo.test', '(47) 98560-2549', 'D0018', 'ME-75', 'Curso concluído', 7.84, 84.1, 'INATIVO'),
    ('Vitória Albuquerque Rosa', '31948939479', DATE '2006-03-12', 'vitoria.rosa.d19@exemplo.test', '(47) 99150-9820', 'D0019', 'ME-75', 'Curso concluído', 9.47, 88.16, 'INATIVO'),
    ('Yuri Hornburg Volkmann', '16210521843', DATE '2006-03-04', 'yuri.volkmann.d20@exemplo.test', '(47) 99600-5320', 'D0020', 'ME-75', 'Curso concluído', 8.11, 93.73, 'INATIVO'),
    ('Letícia Ohde Correia', '24410646060', DATE '2006-02-10', 'leticia.correia.d21@exemplo.test', '(47) 99908-6154', 'D0021', 'ME-75', 'Curso concluído', 7.27, 92.29, 'INATIVO')
     ) AS n(nome, cpf, nascimento, email, telefone, matricula, turma, modulo, media, frequencia, status)
JOIN weg_selection.turma t ON t.codigo = n.turma
ON CONFLICT DO NOTHING;

-- -----------------------------------------------------------------------------
-- 3. Datas relativas a hoje
-- -----------------------------------------------------------------------------
-- Turmas ativas terminando nos próximos 30 dias (ou já vencidas): fim daqui a 90 dias.
-- A indicação só aceita aprendizes que terminam o curso em até 120 dias.
CREATE TEMP TABLE turma_adiada ON COMMIT DROP AS
SELECT id FROM weg_selection.turma
WHERE status = 'ATIVA' AND data_fim IS NOT NULL AND data_fim < CURRENT_DATE + 30;

UPDATE weg_selection.turma SET data_fim = CURRENT_DATE + 90 WHERE id IN (SELECT id FROM turma_adiada);
UPDATE weg_selection.aprendiz
SET data_fim_curso = CURRENT_DATE + 90, atualizado_em = now()
WHERE turma_id IN (SELECT id FROM turma_adiada);

-- -----------------------------------------------------------------------------
-- 4. Notas por matéria: uma para cada disciplina do curso que existe no enum Materia,
--    em torno da média global do aprendiz (de 3,0 a 10,0).
-- -----------------------------------------------------------------------------
INSERT INTO weg_selection.aprendiz_materia (aprendiz_id, materia, nota)
SELECT DISTINCT ON (a.id, m.materia)
       a.id, m.materia,
       round(greatest(3.0, least(10.0,
             coalesce(a.media_global, 7.0) + (pg_temp.sorteio(a.matricula || m.materia) - 500) / 330.0))::numeric, 1)
FROM weg_selection.aprendiz a
JOIN weg_selection.turma t       ON t.id = a.turma_id
JOIN weg_selection.disciplina d  ON d.curso_id = t.curso_id
JOIN materia_enum m              ON pg_temp.norm(m.nome) = pg_temp.norm(d.nome)
WHERE NOT EXISTS (SELECT 1 FROM weg_selection.aprendiz_materia x WHERE x.aprendiz_id = a.id);

-- -----------------------------------------------------------------------------
-- 5. Oportunidades e requisitos
-- -----------------------------------------------------------------------------
-- Vaga de teste com textos "string": vira uma vaga de verdade.
UPDATE weg_selection.oportunidade
SET titulo = 'Aprendiz de Qualidade',
    descricao = 'Apoio nas inspeções de qualidade, registros de não conformidade e indicadores da linha.',
    area = 'Qualidade', local_trabalho = 'Jaraguá do Sul - SC', perfil_pesos = 'PADRAO', atualizado_em = now()
WHERE titulo = 'string';
UPDATE weg_selection.oportunidade_requisito
SET descricao = 'Qualidade e produtividade', tipo = 'TECNICO'
WHERE descricao = 'string';

-- Vagas novas: uma para Química, uma para Elétrica e uma cancelada.
INSERT INTO weg_selection.oportunidade (titulo, descricao, quantidade_vagas, area, local_trabalho, turno,
                                        data_recebimento, prazo_indicacao, perfil_pesos, criado_por, status,
                                        criado_em, atualizado_em, responsavel_nome, responsavel_email)
SELECT n.titulo, n.descricao, n.vagas, n.area, 'Jaraguá do Sul - SC', n.turno, CURRENT_DATE - 5,
       CURRENT_DATE + n.prazo, n.perfil, ref.autor_id, n.status, now(), now(),
       'Gestor da Fábrica Fictício', 'gestor.fabrica@weg.dev'
FROM ref, (VALUES
        ('Aprendiz de Laboratório Químico',
         'Apoio nas análises de tintas e vernizes, preparo de amostras e registro de resultados no laboratório.',
         3, 'Laboratório', 'PRIMEIRO_TURNO', 40, 'FOCO_DESEMPENHO', 'ABERTA'),
        ('Aprendiz de Manutenção Elétrica',
         'Apoio na manutenção preventiva de painéis e motores e na leitura de diagramas elétricos.',
         4, 'Manutenção', 'SEGUNDO_TURNO', 35, 'EQUILIBRADO', 'ABERTA'),
        ('Aprendiz de Robótica',
         'Programação de células robotizadas da linha de motores. Vaga cancelada pela área.',
         2, 'Automação', 'PRIMEIRO_TURNO', 20, 'PADRAO', 'CANCELADA')
     ) AS n(titulo, descricao, vagas, area, turno, prazo, perfil, status)
WHERE NOT EXISTS (SELECT 1 FROM weg_selection.oportunidade o WHERE o.titulo = n.titulo);

-- Prazo futuro para todas as vagas abertas (o ranking só aparece dentro do prazo).
UPDATE weg_selection.oportunidade
SET prazo_indicacao = CURRENT_DATE + 30 + ((id % 4) * 7)::int,
    data_recebimento = least(coalesce(data_recebimento, CURRENT_DATE - 7), CURRENT_DATE),
    atualizado_em = now()
WHERE status = 'ABERTA' AND (prazo_indicacao IS NULL OR prazo_indicacao < CURRENT_DATE + 15);

-- Área de cada vaga aberta sem requisitos, pelo título (o primeiro padrão que casar).
CREATE TEMP TABLE grupo_padrao (prioridade int, padrao text, grupo text) ON COMMIT DROP;
INSERT INTO grupo_padrao VALUES
    (1, 'dados',                                         'DADOS'),
    (2, 'desenvolv|java|program|software|sistemas',      'DEV'),
    (3, 'suporte|redes|infraestrutura',                  'SUPORTE'),
    (4, 'processos industriais|automac|robot|producao',  'AUTOMACAO'),
    (5, 'quimic|laborat',                                'QUIMICA'),
    (6, 'eletric|eletrot|manutencao',                    'ELETRICA'),
    (7, 'recursos humanos|\mrh\M',                       'RH'),
    (8, 'administrativ|comercial|vendas|assistente|auxiliar', 'ADMIN'),
    (9, '.',                                             'GERAL');

CREATE TEMP TABLE oportunidade_grupo ON COMMIT DROP AS
SELECT o.id AS oportunidade_id,
       (SELECT g.grupo FROM grupo_padrao g WHERE pg_temp.norm(o.titulo) ~ g.padrao ORDER BY g.prioridade LIMIT 1) AS grupo
FROM weg_selection.oportunidade o
WHERE o.status = 'ABERTA'
  AND NOT EXISTS (SELECT 1 FROM weg_selection.oportunidade_requisito r WHERE r.oportunidade_id = o.id);

-- Requisitos por área. Técnico: disciplina e nota mínima. Comportamental: competência
-- (a evidência vem das conversas). Obrigatório não atendido elimina; falta de nota não.
CREATE TEMP TABLE requisito_modelo (grupo text, ordem int, descricao text, tipo text, obrigatorio boolean,
                                    nota_minima numeric, competencia text, disciplina text) ON COMMIT DROP;
INSERT INTO requisito_modelo VALUES
    ('DEV',       1, 'Lógica de programação',            'TECNICO',        true,  6.0, NULL, 'Lógica de Programação'),
    ('DEV',       2, 'Desenvolvimento back-end',         'TECNICO',        false, 7.0, NULL, 'Programação Back-End'),
    ('DEV',       3, 'Banco de dados',                   'TECNICO',        false, 7.0, NULL, 'Implantação de Banco de Dados'),
    ('DEV',       4, 'Trabalho em equipe',               'COMPORTAMENTAL', false, NULL, 'Trabalha bem em equipe', NULL),
    ('DADOS',     1, 'Banco de dados',                   'TECNICO',        true,  6.5, NULL, 'Implantação de Banco de Dados'),
    ('DADOS',     2, 'Ciência de dados',                 'TECNICO',        false, 7.0, NULL, 'Ciência de Dados'),
    ('DADOS',     3, 'Inglês técnico',                   'TECNICO',        false, 6.0, NULL, 'Inglês Técnico'),
    ('DADOS',     4, 'Organização',                      'COMPORTAMENTAL', false, NULL, 'Organizado', NULL),
    ('SUPORTE',   1, 'Hardware e software',              'TECNICO',        true,  6.0, NULL, 'Arquitetura de Hardware e Software'),
    ('SUPORTE',   2, 'Redes de comunicação',             'TECNICO',        false, 6.5, NULL, 'Fundamentos de Redes de Comunicação'),
    ('SUPORTE',   3, 'Comunicação com o usuário',        'COMPORTAMENTAL', false, NULL, 'Comunicativo', NULL),
    ('AUTOMACAO', 1, 'Sistemas de manufatura',           'TECNICO',        true,  6.0, NULL, 'Fundamentos de Sistemas de Manufatura - WMS'),
    ('AUTOMACAO', 2, 'Qualidade e produtividade',        'TECNICO',        false, 7.0, NULL, 'Introdução a Qualidade e Produtividade'),
    ('AUTOMACAO', 3, 'Segurança no trabalho',            'TECNICO',        false, 7.0, NULL, 'Saúde e Segurança no Trabalho'),
    ('AUTOMACAO', 4, 'Proatividade',                     'COMPORTAMENTAL', false, NULL, 'Proativo', NULL),
    ('QUIMICA',   1, 'Química analítica',                'TECNICO',        true,  6.0, NULL, 'Química Analítica'),
    ('QUIMICA',   2, 'Técnicas laboratoriais',           'TECNICO',        false, 7.0, NULL, 'Fundamentos das Técnicas Laboratoriais'),
    ('QUIMICA',   3, 'Foco nas análises',                'COMPORTAMENTAL', false, NULL, 'Focado', NULL),
    ('ELETRICA',  1, 'Manutenção elétrica industrial',   'TECNICO',        true,  6.0, NULL, 'Manutenção Elétrica Industrial'),
    ('ELETRICA',  2, 'Fundamentos de eletricidade',      'TECNICO',        false, 7.0, NULL, 'Fundamentos de Eletricidade'),
    ('ELETRICA',  3, 'Responsabilidade',                 'COMPORTAMENTAL', false, NULL, 'Responsável', NULL),
    ('RH',        1, 'Comunicação',                      'COMPORTAMENTAL', true,  NULL, 'Comunicativo', NULL),
    ('RH',        2, 'Organização',                      'COMPORTAMENTAL', false, NULL, 'Organizado', NULL),
    ('RH',        3, 'Desenvolvimento socioprofissional','TECNICO',        false, 7.0, NULL, 'Desenvolvimento Socioprofissional'),
    ('ADMIN',     1, 'Informática aplicada',             'TECNICO',        true,  6.0, NULL, 'Introdução a Tecnologia da Informação e Comunicação'),
    ('ADMIN',     2, 'Inglês técnico',                   'TECNICO',        false, 6.5, NULL, 'Inglês Técnico'),
    ('ADMIN',     3, 'Organização',                      'COMPORTAMENTAL', false, NULL, 'Organizado', NULL),
    ('GERAL',     1, 'Processos e produtos WEG',         'TECNICO',        false, 6.0, NULL, 'Processos e Produtos WEG'),
    ('GERAL',     2, 'Responsabilidade',                 'COMPORTAMENTAL', false, NULL, 'Responsável', NULL);

INSERT INTO weg_selection.oportunidade_requisito (oportunidade_id, descricao, tipo, obrigatorio, nota_minima, competencia_id)
SELECT og.oportunidade_id, rm.descricao, rm.tipo, rm.obrigatorio, rm.nota_minima, c.id
FROM oportunidade_grupo og
JOIN requisito_modelo rm ON rm.grupo = og.grupo
LEFT JOIN weg_selection.competencia_tag c ON pg_temp.norm(c.nome) = pg_temp.norm(rm.competencia)
-- Técnico só entra se a disciplina existir; comportamental, se a competência existir.
WHERE (rm.disciplina IS NULL OR EXISTS (SELECT 1 FROM weg_selection.disciplina d
                                        WHERE pg_temp.norm(d.nome) = pg_temp.norm(rm.disciplina)))
  AND (rm.competencia IS NULL OR c.id IS NOT NULL)
ORDER BY og.oportunidade_id, rm.ordem;

-- Requisito técnico -> disciplina de mesmo nome (o matching compara pelo nome).
INSERT INTO weg_selection.requisito_disciplina (requisito_id, disciplina_id)
SELECT r.id,
       (SELECT min(d.id) FROM weg_selection.disciplina d WHERE pg_temp.norm(d.nome) = pg_temp.norm(rm.disciplina))
FROM oportunidade_grupo og
JOIN requisito_modelo rm ON rm.grupo = og.grupo AND rm.disciplina IS NOT NULL
JOIN weg_selection.oportunidade_requisito r ON r.oportunidade_id = og.oportunidade_id AND r.descricao = rm.descricao
WHERE EXISTS (SELECT 1 FROM weg_selection.disciplina d WHERE pg_temp.norm(d.nome) = pg_temp.norm(rm.disciplina));

-- -----------------------------------------------------------------------------
-- 6. Conversas e áreas de interesse dos aprendizes novos
-- -----------------------------------------------------------------------------
CREATE TEMP TABLE conversa_modelo (n int, assunto text, conteudo text, competencia text) ON COMMIT DROP;
INSERT INTO conversa_modelo VALUES
    (0, 'Acompanhamento do módulo', 'Ajudou os colegas a revisar o projeto e mostrou colaboração durante a sprint.', 'Trabalha bem em equipe'),
    (1, 'Feedback do projeto',      'Apresentou o trabalho com boa comunicação e explicou as decisões técnicas com clareza.', 'Comunicativo'),
    (2, 'Acompanhamento do módulo', 'Entregou as atividades no prazo, com organização do repositório e planejamento das tarefas.', 'Organizado'),
    (3, 'Conversa individual',      'Tomou a iniciativa de propor melhorias no código e buscou resolver os problemas com autonomia.', 'Proativo'),
    (4, 'Feedback do projeto',      'Mantém concentração nas aulas práticas e atenção aos detalhes dos testes.', 'Focado'),
    (5, 'Conversa individual',      'Demonstra responsabilidade e pontualidade em todas as entregas do semestre.', 'Responsável');

CREATE TEMP TABLE conversa_nova ON COMMIT DROP AS
SELECT a.id AS aprendiz_id, t.coordenador_id AS usuario_id, m.assunto, m.conteudo, m.competencia,
       now() - make_interval(days => 5 + k * 17 + pg_temp.sorteio(a.matricula) % 10) AS quando
FROM weg_selection.aprendiz a
JOIN weg_selection.turma t ON t.id = a.turma_id
CROSS JOIN generate_series(0, 1) AS k
JOIN conversa_modelo m ON m.n = (pg_temp.sorteio(a.matricula || k) + k * 3) % 6
WHERE a.matricula LIKE 'D0%' AND t.coordenador_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM weg_selection.conversa c WHERE c.aprendiz_id = a.id);

INSERT INTO weg_selection.conversa (aprendiz_id, usuario_id, data_conversa, assunto, conteudo, criado_em)
SELECT aprendiz_id, usuario_id, quando, assunto, conteudo, quando FROM conversa_nova;

INSERT INTO weg_selection.conversa_tag (conversa_id, competencia_id)
SELECT c.id, ct.id
FROM conversa_nova n
JOIN weg_selection.conversa c ON c.aprendiz_id = n.aprendiz_id AND c.conteudo = n.conteudo AND c.data_conversa = n.quando
JOIN weg_selection.competencia_tag ct ON pg_temp.norm(ct.nome) = pg_temp.norm(n.competencia);

INSERT INTO weg_selection.aprendiz_area_interesse (aprendiz_id, area_interesse_id)
SELECT DISTINCT a.id, ai.id
FROM weg_selection.aprendiz a
JOIN weg_selection.area_interesse ai ON pg_temp.sorteio(a.matricula || ai.nome) % 4 = 0
                                      OR pg_temp.norm(ai.nome) IN ('programacao', 'banco de dados')
WHERE a.matricula LIKE 'D0%'
  AND NOT EXISTS (SELECT 1 FROM weg_selection.aprendiz_area_interesse x WHERE x.aprendiz_id = a.id);

-- -----------------------------------------------------------------------------
-- 7. Processo seletivo coerente
-- -----------------------------------------------------------------------------
-- 7.1 Indicação aprovada e alocada com entrevista marcada como reprovada: vale a aprovação.
UPDATE weg_selection.entrevista e
SET status = 'APROVADO', atualizado_em = now()
FROM weg_selection.indicacao i
WHERE e.indicacao_id = i.id AND i.status = 'APROVADA' AND e.status <> 'APROVADO'
  AND EXISTS (SELECT 1 FROM weg_selection.alocacao al WHERE al.indicacao_id = i.id);
UPDATE weg_selection.resultado_entrevista r
SET resultado = 'APROVADO'
FROM weg_selection.entrevista e
WHERE r.entrevista_id = e.id AND e.status = 'APROVADO' AND r.resultado <> 'APROVADO';

-- 7.2 Um aprendiz só fica em uma vaga: com duas alocações ativas, a mais antiga é encerrada.
UPDATE weg_selection.alocacao a
SET status = 'ENCERRADA'
FROM weg_selection.indicacao i
WHERE i.id = a.indicacao_id AND a.status = 'ATIVA'
  AND EXISTS (SELECT 1 FROM weg_selection.alocacao a2
              JOIN weg_selection.indicacao i2 ON i2.id = a2.indicacao_id
              WHERE i2.aprendiz_id = i.aprendiz_id AND a2.status = 'ATIVA'
                AND (a2.criado_em, a2.id) > (a.criado_em, a.id));

-- 7.3 Indicação ainda "indicada" com entrevista já decidida: segue o resultado. Se o
--     aprendiz já foi aprovado em outra vaga, a indicação é retirada.
UPDATE weg_selection.indicacao i
SET status = CASE
                 WHEN e.status = 'REPROVADO' THEN 'REPROVADA'
                 WHEN EXISTS (SELECT 1 FROM weg_selection.indicacao o
                              WHERE o.aprendiz_id = i.aprendiz_id AND o.id <> i.id AND o.status = 'APROVADA') THEN 'RETIRADA'
                 ELSE 'APROVADA'
             END,
    observacao = CASE
                     WHEN e.status = 'APROVADO' AND EXISTS (SELECT 1 FROM weg_selection.indicacao o
                              WHERE o.aprendiz_id = i.aprendiz_id AND o.id <> i.id AND o.status = 'APROVADA')
                     THEN 'Retirada: aprendiz aprovado em outra vaga.'
                     ELSE i.observacao
                 END,
    atualizado_em = now()
FROM weg_selection.entrevista e
WHERE e.indicacao_id = i.id AND i.status IN ('INDICADA', 'EM_ENTREVISTA') AND e.status IN ('APROVADO', 'REPROVADO');

-- 7.4 Entrevista "agendada" de indicação já decidida: recebe o resultado.
UPDATE weg_selection.entrevista e
SET status = CASE i.status WHEN 'APROVADA' THEN 'APROVADO' ELSE 'REPROVADO' END, atualizado_em = now()
FROM weg_selection.indicacao i
WHERE e.indicacao_id = i.id AND e.status = 'AGENDADA' AND i.status IN ('APROVADA', 'REPROVADA');

-- 7.5 Aprovada ou reprovada sem entrevista: cria a entrevista que a decidiu.
INSERT INTO weg_selection.entrevista (indicacao_id, agendado_por, data_hora, local_entrevista, observacao, status,
                                      criado_em, atualizado_em, gestor)
SELECT i.id, ref.autor_id, i.atualizado_em - interval '1 day', 'Sala de entrevistas - WEG II',
       'Entrevista com o gestor da área.', CASE i.status WHEN 'APROVADA' THEN 'APROVADO' ELSE 'REPROVADO' END,
       i.atualizado_em - interval '3 days', i.atualizado_em, 'Gestor da Fábrica Fictício'
FROM weg_selection.indicacao i, ref
WHERE i.status IN ('APROVADA', 'REPROVADA')
  AND NOT EXISTS (SELECT 1 FROM weg_selection.entrevista e WHERE e.indicacao_id = i.id);

-- 7.6 Toda entrevista decidida tem o resultado registrado.
INSERT INTO weg_selection.resultado_entrevista (entrevista_id, resultado, observacao, registrado_por, registrado_em)
SELECT e.id, e.status,
       CASE e.status WHEN 'APROVADO' THEN 'Boa comunicação e domínio do conteúdo técnico.'
                     ELSE 'Precisa se aprofundar no conteúdo técnico da vaga.' END,
       ref.autor_id, e.atualizado_em
FROM weg_selection.entrevista e, ref
WHERE e.status IN ('APROVADO', 'REPROVADO')
  AND NOT EXISTS (SELECT 1 FROM weg_selection.resultado_entrevista r WHERE r.entrevista_id = e.id);

-- 7.7 Entrevistas agendadas no passado vão para os próximos dias (aparecem na agenda).
UPDATE weg_selection.entrevista e
SET data_hora = (CURRENT_DATE + 2 + (e.id % 3)::int)::timestamp + time '14:00', atualizado_em = now()
WHERE e.status = 'AGENDADA' AND (e.data_hora IS NULL OR e.data_hora < now());

-- 7.8 Exemplos de cada etapa na vaga com mais indicações paradas em "indicada":
--     as duas melhores vão para entrevista, a terceira é reprovada e a última é retirada.
--     Só entram aprendizes sem outra entrevista ou aprovação em andamento.
CREATE TEMP TABLE etapa ON COMMIT DROP AS
WITH vaga AS (
    SELECT i.oportunidade_id
    FROM weg_selection.indicacao i
    WHERE i.status = 'INDICADA' AND NOT EXISTS (SELECT 1 FROM weg_selection.entrevista e WHERE e.indicacao_id = i.id)
    GROUP BY i.oportunidade_id
    HAVING count(*) >= 5
    ORDER BY count(*) DESC, i.oportunidade_id
    LIMIT 1
), livres AS (
    SELECT i.id, i.aprendiz_id,
           row_number() OVER (ORDER BY i.ranking_score DESC NULLS LAST, i.id) AS pos,
           count(*) OVER () AS total
    FROM weg_selection.indicacao i
    JOIN vaga v ON v.oportunidade_id = i.oportunidade_id
    WHERE i.status = 'INDICADA'
      AND NOT EXISTS (SELECT 1 FROM weg_selection.entrevista e WHERE e.indicacao_id = i.id)
      AND NOT EXISTS (SELECT 1 FROM weg_selection.indicacao o
                      WHERE o.aprendiz_id = i.aprendiz_id AND o.id <> i.id
                        AND o.status IN ('EM_ENTREVISTA', 'APROVADA'))
)
SELECT id, CASE WHEN pos IN (1, 2) THEN 'EM_ENTREVISTA'
                WHEN pos = 3 THEN 'REPROVADA'
                ELSE 'RETIRADA' END AS novo, pos
FROM livres
WHERE pos <= 3 OR pos = total;

UPDATE weg_selection.indicacao i
SET status = et.novo,
    observacao = CASE et.novo WHEN 'RETIRADA' THEN 'Retirada pelo coordenador: o aprendiz desistiu da vaga.' ELSE i.observacao END,
    atualizado_em = now() - interval '1 day'
FROM etapa et
WHERE et.id = i.id;

INSERT INTO weg_selection.entrevista (indicacao_id, agendado_por, data_hora, local_entrevista, observacao, status,
                                      criado_em, atualizado_em, gestor)
SELECT et.id, ref.autor_id,
       CASE et.novo WHEN 'EM_ENTREVISTA' THEN (CURRENT_DATE + 1 + et.pos::int)::timestamp + time '09:30'
                    ELSE (CURRENT_DATE - 3)::timestamp + time '10:00' END,
       'Sala de entrevistas - WEG II', 'Chegar com 10 minutos de antecedência e trazer documento com foto.',
       CASE et.novo WHEN 'EM_ENTREVISTA' THEN 'AGENDADA' ELSE 'REPROVADO' END,
       now() - interval '4 days', now() - interval '1 day', 'Gestor da Fábrica Fictício'
FROM etapa et, ref
WHERE et.novo IN ('EM_ENTREVISTA', 'REPROVADA');

INSERT INTO weg_selection.resultado_entrevista (entrevista_id, resultado, observacao, registrado_por, registrado_em)
SELECT e.id, 'REPROVADO', 'Precisa se aprofundar no conteúdo técnico da vaga.', ref.autor_id, now() - interval '1 day'
FROM weg_selection.entrevista e JOIN etapa et ON et.id = e.indicacao_id, ref
WHERE et.novo = 'REPROVADA'
  AND NOT EXISTS (SELECT 1 FROM weg_selection.resultado_entrevista r WHERE r.entrevista_id = e.id);

-- 7.9 Sinal "indicado" do aprendiz conforme as indicações em andamento.
UPDATE weg_selection.aprendiz a
SET indicado = EXISTS (SELECT 1 FROM weg_selection.indicacao i
                       WHERE i.aprendiz_id = a.id AND i.status IN ('INDICADA', 'EM_ENTREVISTA', 'APROVADA'))
WHERE a.indicado IS DISTINCT FROM EXISTS (SELECT 1 FROM weg_selection.indicacao i
                       WHERE i.aprendiz_id = a.id AND i.status IN ('INDICADA', 'EM_ENTREVISTA', 'APROVADA'));

-- -----------------------------------------------------------------------------
-- 8. Histórico do processo (mesmos eventos que a API grava)
-- -----------------------------------------------------------------------------
INSERT INTO weg_selection.historico_processo (usuario_id, evento, status_anterior, status_novo, dados, criado_em,
                                              entidade_id, entidade_tipo)
SELECT i.coordenador_id, 'INDICACAO_CRIADA', NULL, 'INDICADA', jsonb_build_object('indicacaoId', i.id), i.criada_em,
       x.entidade_id, x.entidade_tipo
FROM weg_selection.indicacao i
CROSS JOIN LATERAL (VALUES ('INDICACAO', i.id), ('APRENDIZ', i.aprendiz_id), ('OPORTUNIDADE', i.oportunidade_id))
           AS x(entidade_tipo, entidade_id)
WHERE NOT EXISTS (SELECT 1 FROM weg_selection.historico_processo h
                  WHERE h.entidade_tipo = 'INDICACAO' AND h.entidade_id = i.id AND h.evento = 'INDICACAO_CRIADA');

CREATE TEMP TABLE transicao (status text, ordem int, de text, para text) ON COMMIT DROP;
INSERT INTO transicao VALUES
    ('EM_ENTREVISTA', 1, 'INDICADA', 'EM_ENTREVISTA'),
    ('APROVADA',      1, 'INDICADA', 'EM_ENTREVISTA'),
    ('APROVADA',      2, 'EM_ENTREVISTA', 'APROVADA'),
    ('REPROVADA',     1, 'INDICADA', 'EM_ENTREVISTA'),
    ('REPROVADA',     2, 'EM_ENTREVISTA', 'REPROVADA'),
    ('RETIRADA',      1, 'INDICADA', 'RETIRADA');

INSERT INTO weg_selection.historico_processo (usuario_id, evento, status_anterior, status_novo, dados, criado_em,
                                              entidade_id, entidade_tipo)
SELECT CASE WHEN t.para = 'RETIRADA' THEN i.coordenador_id ELSE ref.autor_id END,
       x.evento, t.de, t.para, jsonb_build_object('indicacaoId', i.id),
       i.atualizado_em - make_interval(days => 2 - t.ordem), x.entidade_id, x.entidade_tipo
FROM weg_selection.indicacao i
JOIN transicao t ON t.status = i.status
CROSS JOIN ref
CROSS JOIN LATERAL (VALUES ('INDICACAO', i.id, 'STATUS_ALTERADO'), ('APRENDIZ', i.aprendiz_id, 'INDICACAO_STATUS_ALTERADO'))
           AS x(entidade_tipo, entidade_id, evento)
WHERE NOT EXISTS (SELECT 1 FROM weg_selection.historico_processo h
                  WHERE h.entidade_tipo = 'INDICACAO' AND h.entidade_id = i.id AND h.evento = 'STATUS_ALTERADO'
                    AND h.status_novo = t.para);

INSERT INTO weg_selection.historico_processo (usuario_id, evento, status_anterior, status_novo, dados, criado_em,
                                              entidade_id, entidade_tipo)
SELECT coalesce(al.responsavel_id, ref.gestao_id), 'ALOCACAO_CRIADA', NULL, i.status,
       jsonb_build_object('areaDestino', al.area_destino, 'dataAlocacao', al.data_alocacao::text),
       al.criado_em, i.id, 'INDICACAO'
FROM weg_selection.alocacao al
JOIN weg_selection.indicacao i ON i.id = al.indicacao_id
CROSS JOIN ref
WHERE NOT EXISTS (SELECT 1 FROM weg_selection.historico_processo h
                  WHERE h.entidade_tipo = 'INDICACAO' AND h.entidade_id = i.id AND h.evento = 'ALOCACAO_CRIADA');

COMMENT ON SCHEMA weg_selection IS 'dados-demonstracao v1';
COMMIT;

\echo '[dados-demonstracao] Dados de demonstracao aplicados.'
