# SPEC 004 — Matching por critérios (sem IA)

**RFs:** RF12, RF13 · **Telas:** ranking de candidatos da oportunidade, Ranking da turma, Informações do Aprendiz · **Depende de:** 001, 002, 003

## 1. Objetivo
Para uma oportunidade, listar os aprendizes elegíveis e ordená-los por **filtros e pontuação com pesos**, mostrando *por que* cada um subiu. O sistema recomenda; o coordenador decide.

## 2. Decisões fechadas
- **Sem IA e sem RAG.** Cálculo determinístico: mesma entrada, mesma saída.
- **Perfis de pesos prontos** (o gestor só escolhe entre eles; sem pesos livres).
- **Tags de competência** formam uma lista fixa, mantida pelo time (spec 002).
- **Empate:** ordem alfabética do nome; posições sequenciais (1, 2, 3…), sem posição repetida.
- **PCD e qualquer dado de saúde ficam fora** do cálculo e da resposta (constituição, regra 4).

## 3. Perfis de pesos
| Perfil | Média relevante | Obrigatórios | Desejáveis | Média global |
|---|---|---|---|---|
| `EQUILIBRADO` | 40 | 30 | 20 | 10 |
| `FOCO_DESEMPENHO` | 50 | 25 | 10 | 15 |

## 4. Cálculo (score 0–100, arredondado ao inteiro)
- **Média relevante** = peso × (média das notas nas disciplinas ligadas aos requisitos técnicos da vaga ÷ 10). Disciplina sem nota é ignorada (`SEM_NOTA`). Nenhuma nota nas disciplinas da vaga → usa a média global e marca o alerta `USOU_MEDIA_GLOBAL`.
- **Obrigatórios** = peso × (atendidos ÷ total). **Desejáveis** = peso × (atendidos ÷ total). Se a vaga não tem requisitos daquele tipo, a fatia sai integral para todos.
- **Média global** = peso × (média global ÷ 10).

**Status de cada requisito**
| Status | Quando | Efeito |
|---|---|---|
| `ATENDE` | técnico: média nas disciplinas ≥ nota mínima · comportamental: ≥ 1 evidência (tag ou palavra-chave) | pontua |
| `NAO_ATENDE` | técnico com nota **abaixo** do mínimo | em requisito **obrigatório elimina** o aprendiz |
| `SEM_NOTA` | disciplina ainda não cursada | não pontua, não elimina, gera alerta |
| `SEM_REGISTRO` | nenhuma evidência nas conversas | não pontua, não elimina, gera alerta ("falta de registro não é falta de competência") |

Nota mínima padrão 7,0 **[CONFIRMAR]**.

## 5. Critérios de aceite
**RF12 — Aprendizes por oportunidade**
- **RF12-A1** Oportunidade indisponível → `resultado=SOMENTE_VISUALIZACAO`, sem ranking.
- **RF12-A2** Candidatos: aprendiz `ATIVO`, situação `SEM_OPORTUNIDADE`, no escopo do coordenador, ainda não indicado e com frequência ≥ `frequenciaMin` (parâmetro opcional).
- **RF12-A3** Obrigatório `NAO_ATENDE` elimina; `SEM_NOTA` e `SEM_REGISTRO` não eliminam.
- **RF12-A4** Sem candidatos → `resultado=NENHUMA_INDICACAO`, mensagem "Aguardando nova oportunidade".
- **RF12-A5** Oportunidade inexistente → `404`; fora do escopo → `403`.
- **RF12-A6** Ordenação por score decrescente e, no empate, por nome A–Z; só o 1º tem `destaque=true`.
- **RF12-A7** Cada item traz `composicao` (pontos/máximo por critério), `requisitos` (status e detalhe, ex.: "Back-End 9,9 · Banco de dados 9,7"), média global, média relevante e `alertas`.
- **RF12-A8** `perfilPesos` na consulta **simula** outro perfil sem salvar; o perfil salvo da vaga é o padrão.
- **RF12-A9** Trechos de conversa só aparecem com `CONVERSA_VISUALIZAR`; sem ela, apenas a contagem de evidências.
- **RF12-A10** O cálculo e a resposta não usam nem expõem PCD.
- **RF12-A11** A consulta não altera estado nenhum (regra 1).

**RF13 — Classificação técnica**
- **RF13-A1** `GET /turmas/{id}/ranking`: aprendizes da turma por média global decrescente, desempate por nome A–Z, posição sequencial, escala 0–10, paginado.
- **RF13-A2** `GET /aprendizes/{id}/ranking`: posição do aprendiz na turma e a média.
- **RF13-A3** "Classificação técnica" = média global **[CONFIRMAR]**; não há coluna própria.
- **RF13-A4** Só aprendizes `ATIVO`; restrito ao escopo e a `RANKING_VISUALIZAR`.

## 6. API
`GET /oportunidades/{id}/candidatos` (`perfilPesos`, `frequenciaMin`, `page`, `size`) · `GET /turmas/{id}/ranking` · `GET /aprendizes/{id}/ranking` · `GET /perfis-pesos` · `GET /competencias` · `GET /disciplinas`

## 7. Dados
`disciplina`, `aprendiz_nota`, `requisito_disciplina`, `competencia_tag` (`sinonimos text[]`), `conversa_tag`, `oportunidade_requisito` (+ `obrigatorio`, `nota_minima`), `oportunidade.perfil_pesos`, `vw_aprendiz_situacao`. Busca por palavra-chave: `to_tsvector('portuguese', conversa.conteudo)` com índice GIN.
**Saem do projeto:** `recomendacao`, pgvector/`vector_store`, views `vw_*_ia`.

## 8. Testes
Lógica pura, sem banco e sem rede: perfis de pesos, status dos requisitos, eliminação, empate alfabético, simulação sem efeito colateral. Nome com o ID, ex.: `rf12_a6_empate_desempata_por_nome`.
