# SPEC 003 — Oportunidades e requisitos

**RFs:** RF08, RF09, RF10, RF11 (+ atribuição de coordenador) · **Telas:** cadastro/edição e detalhe da oportunidade · **Depende de:** 000 · **Alimenta:** 004

## 1. Objetivo
Cadastrar e validar oportunidades com **requisitos estruturados** (obrigatório ou desejável) e um **perfil de pesos**, consultá-las, controlar a situação e definir quais coordenadores podem indicar.

## 2. Critérios de aceite
**RF08 — Cadastro**
- **RF08-A1** `POST /oportunidades` com título, área, quantidade de vagas (≥ 1), local, turno, prazo, `perfilPesos` e requisitos → `201`.
- **RF08-A2** Requisito tem `tipo`: `TECNICO` (liga a uma ou mais disciplinas e tem `notaMinima`) ou `COMPORTAMENTAL` (liga a uma competência da lista fixa).
- **RF08-A3** Cada requisito é `obrigatorio` (sim/não); o padrão é desejável.
- **RF08-A4** `perfilPesos` é um dos perfis prontos (`EQUILIBRADO` por padrão, `FOCO_DESEMPENHO`); valor livre → `400`.
- **RF08-A5** O criador fica em `criado_por`.

**RF09 — Validação**
- **RF09-A1** Campo obrigatório ausente → status `PENDENTE_COMPLEMENTO`; a vaga não fica disponível.
- **RF09-A2** Requisito `TECNICO` sem disciplina, ou `COMPORTAMENTAL` com competência fora da lista → `400`.
- **RF09-A3** `notaMinima` fora de 0–10 → `400`. Prazo anterior à data de recebimento → `400`.
- **RF09-A4** Ao completar os dados, a oportunidade vai a `ABERTA`.

**RF10 — Consulta e filtragem**
- **RF10-A1** `GET /oportunidades` com `status`, `area`, `unidadeId`, `disponivel`, `busca`, paginado.
- **RF10-A2** `GET /oportunidades/{id}` traz detalhes, requisitos (obrigatório/desejável), perfil de pesos, coordenadores e `disponivel`.
- **RF10-A3** Coordenador vê oportunidades onde está atribuído ou do seu escopo. **[CONFIRMAR]**

**RF11 — Situação**
- **RF11-A1** `PATCH /oportunidades/{id}/status` só aceita transições válidas; inválida → `422`. `CANCELADA` e `FINALIZADA` são finais.
- **RF11-A2** Toda transição grava auditoria.
- **RF11-A3** `PUT /oportunidades/{id}/coordenadores` define quem pode indicar (usuários ativos com `INDICACAO_CRIAR`).
- **RF11-A4** Alterar requisitos ou perfil de pesos **não** muda indicações já feitas (elas guardam o registro do momento, spec 005).

## 3. Máquina de estados
```
PENDENTE_COMPLEMENTO → ABERTA → EM_ANALISE → EM_ENTREVISTA → FINALIZADA
(qualquer estado não final) → CANCELADA
```
**Disponível** = `ABERTA` + dentro do prazo + vaga livre (`vw_oportunidade_disponivel`).

## 4. API
`GET|POST /oportunidades` · `GET|PUT /oportunidades/{id}` · `PATCH /oportunidades/{id}/status` · `PUT /oportunidades/{id}/coordenadores` · `GET /perfis-pesos` · `GET /disciplinas` · `GET /competencias`

## 5. Dados
`oportunidade` (+ `perfil_pesos`), `oportunidade_requisito` (+ `obrigatorio`, `nota_minima`, `competencia_id`), `requisito_disciplina`, `oportunidade_coordenador`, `vw_oportunidade_disponivel`.
**[DADOS]** não constam no DER: colunas novas em `oportunidade`: `setor`, `unidade_id`, `carga_horaria_horas`, `tipo`, `modalidade`, `data_prevista_inicio`, `local_alocacao`, `origem`, telefone do responsável; empresa e estabelecimento (CNPJ).

**Responsável pela vaga (gestor da fábrica):** `oportunidade.responsavel_nome` (até 150) e `oportunidade.responsavel_email` (até 254), opcionais e em texto livre, porque o gestor da fábrica normalmente não é usuário do sistema. Script: `docs/sql/oportunidade_responsavel.sql`. O nome aparece no e-mail de entrevista agendada e, quando o agendamento não informa quem conduz a entrevista, é gravado em `entrevista.gestor`.

## 6. Dúvidas **[CONFIRMAR]**
Lista de campos obrigatórios; quem pode cancelar; exigir ao menos um requisito por vaga.
