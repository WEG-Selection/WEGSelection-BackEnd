# SPEC 006 — Indicadores

**RFs:** RF18, RF20 · **Telas:** Dashboard ("Geral do CTW") · **Depende de:** 001, 003, 005

## 1. Objetivo
Dar visão agregada do processo: situação dos aprendizes por turma e andamento das oportunidades.

## 2. Critérios de aceite
**RF18 — Painel por turma**
- **RF18-A1** `GET /dashboard/resumo` devolve total de aprendizes, taxa de alocação e a distribuição `alocados` / `emProcesso` / `semOportunidade`, com filtro `turmaId` e `unidadeId`.
- **RF18-A2** `GET /dashboard/turmas` devolve, por turma, o total e as três situações (barras empilhadas); clicar numa barra filtra o resumo por aquela turma.
- **RF18-A3** Invariante: `alocados + emProcesso + semOportunidade = total`.
- **RF18-A4** Turma sem aprendizes aparece com zeros (não some).

**RF20 — Indicadores de oportunidades**
- **RF20-A1** `GET /indicadores/oportunidades` devolve vagas abertas, vagas cadastradas e percentual (ex.: 20/35 = 57%) e contagem por status.
- **RF20-A2** Percentuais arredondados ao inteiro mais próximo; denominador zero → `0`.

**Escopo**
- **RF18-A5** Gestão vê todo o CTW; coordenador, apenas suas turmas; autor do processo, apenas suas oportunidades. Exige `INDICADORES_VISUALIZAR`.

## 3. Definições
| Indicador | Cálculo |
|---|---|
| Alocados | situação `ALOCADO` (alocação `ATIVA`) |
| Em processo | situação `INDICADO` (indicação `INDICADA`, `EM_ENTREVISTA` ou `APROVADA`) |
| Sem oportunidade | situação `SEM_OPORTUNIDADE` |
| Taxa de alocação | alocados ÷ total |
| Vagas abertas | soma de vagas livres em `vw_oportunidade_disponivel` |

## 4. API
`GET /dashboard/resumo` · `GET /dashboard/turmas` · `GET /indicadores/oportunidades`

## 5. Dados
Somente leitura sobre `vw_aprendiz_situacao`, `vw_oportunidade_disponivel`, `turma`. Sem tabelas novas; cache opcional se o volume crescer.

## 6. Dúvidas **[CONFIRMAR]**
O que o seletor "Geral do CTW" filtra; indicadores específicos de coordenador e de autor do processo; "Em processo" inclui `APROVADA` que ainda não foi alocada?
