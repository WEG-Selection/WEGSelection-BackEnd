# Constituição do WEG Selection

Regras que **nenhuma spec, código ou teste pode violar**. Se uma spec precisar quebrar uma regra, a mudança começa aqui, com aprovação do time.

> Nota: o texto das 5 regras abaixo é uma proposta minha a partir do que conhecemos do projeto (a regra #3 já nasce "por permissão", como pedido). Ajuste a redação à versão oficial do time.

## As 5 regras inquebráveis

| # | Regra | Como se verifica |
|---|---|---|
| 1 | **O sistema recomenda, o Coordenador decide.** O matching é consulta pura e nunca altera estado. Indicar exige ação humana explícita. | `GET /candidatos` não escreve nada; teste prova que consultar o ranking não cria indicação |
| 2 | **Escopo antes de tudo.** Dado fora do escopo (unidade/turma) do usuário não é lido, listado, retornado nem enviado à IA. | Teste de escopo em cada listagem e detalhe; `403` no detalhe, omissão na lista |
| 3 | **Acesso por permissão, definida pelo perfil.** Cada usuário tem um perfil (`usuario.role`) e cada perfil tem um conjunto fixo de permissões, declarado em **um único lugar** do código. Os endpoints verificam o **código da permissão**, nunca o nome do perfil. Proibido `if role == X` nos serviços. | Teste da matriz perfil → permissões e teste de endpoint por permissão; revisão de PR contra comparação direta de perfil |
| 4 | **Dado sensível é protegido.** CPF sempre mascarado; dados pessoais, de contato e de saúde (ex.: PCD) nunca entram em log, no cálculo do matching nem em resposta de quem não tem permissão. Texto de conversa só para `CONVERSA_VISUALIZAR` (exceção validada com a stakeholder: a última conversa "Vagas de interesse", completa, para o autor do processo, RF22-A6). | Testes de máscara e de permissão; teste prova que PCD não altera o score |
| 5 | **Todo estado é válido e rastreável.** Só existem transições previstas, sem duplicidade (ex.: mesma indicação ativa), e cada mudança grava em `historico_processo`. | Máquinas de estado testadas; índice único parcial; teste de auditoria por transição |

## Como trabalhamos (SDD)

1. **Spec primeiro.** Uma mudança de regra altera a `spec.md` e o `openapi.yaml` antes do código.
2. **Critérios rastreáveis.** Cada critério tem ID (`RF14-A2`). O nome do teste carrega o ID (`rf14_a2_impede_duplicidade`).
3. **Fluxo:** spec → contrato (`openapi.yaml`) → testes → código → verificação contra a spec.
4. **Uma spec = uma funcionalidade.** O pacote Java espelha a pasta da spec (*package by feature*): `acesso`, `aprendiz`, `conversa`, `oportunidade`, `matching`, `indicacao`, `indicador`, `auditoria`.
5. **Testes de regra não dependem de banco nem de rede** (lógica pura e portas com dublês). Integração real fica em testes separados.

## Convenções

- Erros: `application/problem+json`, mensagem sem vazar detalhe interno.
- Datas ISO-8601; ids numéricos (`bigint`); paginação `page`/`size`.
- API em `/api/v1`. Cada operação do `openapi.yaml` declara `x-permission` e `x-spec`.
- Marcações nas specs: **[CONFIRMAR]** = suposição minha que precisa de validação do negócio · **[DADOS]** = exige mudança no banco (schema v3).

## Índice

| Spec | Tema | RFs |
|---|---|---|
| 000 | Login, perfis e permissões | RF01, RF02 |
| 001 | Aprendizes e turmas | RF03, RF04, RF07, RF19 |
| 002 | Conversas e interesses | RF05, RF06 |
| 003 | Oportunidades e requisitos | RF08, RF09, RF10, RF11 |
| 004 | Matching por critérios (sem IA) | RF12, RF13 |
| 005 | Indicações, entrevistas e alocação | RF14, RF15, RF16, RF17 |
| 006 | Indicadores | RF18, RF20 |
| 007 | Histórico e carga de dados | RF21 + seed |
| 008 | Aprendizes do autor do processo | RF22 |
| 009 | Correções do administrador | RF23 |
| 010 | Observabilidade do administrador | RF24 |
