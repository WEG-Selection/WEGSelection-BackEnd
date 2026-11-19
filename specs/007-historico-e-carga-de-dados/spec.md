# SPEC 007 — Histórico e carga de dados

**RFs:** RF21 + seed · **Constituição:** regra 5

## 1. Objetivo
Garantir rastreabilidade de todas as mudanças relevantes e fornecer dados iniciais **fictícios** para desenvolvimento e demonstração.

## 2. Critérios de aceite
**RF21 — Histórico de alterações**
- **RF21-A1** Gravam em `historico_processo`: mudança de status de oportunidade e indicação, registro/cancelamento de indicação, agendamento e resultado de entrevista, alocação, atualização acadêmica, troca de perfil e alteração de escopo.
- **RF21-A2** Cada registro tem evento, usuário, data, status anterior e novo, e dados em JSON.
- **RF21-A3** O histórico é **somente-acréscimo**: não há `UPDATE` nem `DELETE` via aplicação (bloqueado por gatilho ou permissão do banco).
- **RF21-A4** `GET /oportunidades/{id}/historico`, `GET /indicacoes/{id}/historico` e `GET /aprendizes/{id}/historico`, mais recentes primeiro, exigem `HISTORICO_VISUALIZAR` e respeitam o escopo.
- **RF21-A5** Se a mudança falha, nenhum histórico é gravado (mesma transação).

**Seed**
- **RF21-A6** Migrações versionadas (Flyway), numeradas em sequência por ordem de criação e com nome descritivo; migração já aplicada nunca é editada. Dados de referência (ex.: catálogo de competências) ficam em migrações próprias; dados de demonstração ficam fora de `db/migration`, em pasta carregada só no profile `dev`.
- **RF21-A7** O seed é **idempotente** e usa **apenas dados fictícios**.
- **RF21-A8** Dados de demonstração: unidade(s), cursos, turmas (incluindo uma perto da formatura), ~20 aprendizes em situações variadas, áreas de interesse, disciplinas (Programação Back-End, Programação Front-end, Implantação de banco de dados) com notas, competências do catálogo, conversas com e sem tags (alguns aprendizes sem histórico), 3 oportunidades (uma indisponível, uma `PENDENTE_COMPLEMENTO`), um usuário por perfil.
- **RF21-A9** Senhas do seed vêm de variável de ambiente; nunca ficam no repositório.
- **RF21-A10** O seed de demonstração **não roda em produção** (profile).
- **RF21-A11** `GET /historico-coordenacao` recebe `tipo` (`APROVADOS` ou `ENTREVISTAS`) e `turmaId` opcional, sem ordenação enviada pelo cliente. `APROVADOS` lista aprendiz e vaga; `ENTREVISTAS` lista entrevistas e resultados. A consulta inclui apenas turmas vinculadas ao usuário; turma solicitada fora do escopo → `403`. Os itens vêm mais recentes primeiro.

## 3. API
`GET /oportunidades/{id}/historico` · `GET /indicacoes/{id}/historico` · `GET /aprendizes/{id}/historico`
· `GET /historico-coordenacao`

## 4. Dados
`historico_processo`, migrações em `db/migration`. Dados 100% **fictícios** (nomes, CPFs sintéticos válidos, matrículas únicas).
