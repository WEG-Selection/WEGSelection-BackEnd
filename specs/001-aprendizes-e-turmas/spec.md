# SPEC 001 — Aprendizes e turmas

**RFs:** RF03, RF04, RF07, RF19 · **Telas:** Dashboard (filtros), detalhe do aprendiz · **Depende de:** 000

## 1. Objetivo
Cadastrar, consultar e manter dados acadêmicos de aprendizes e identificar quem está perto de concluir o curso.

## 2. Critérios de aceite
**RF03 — Cadastro**
- **RF03-A1** Cadastro com nome, turma, matrícula e demais dados → `201`.
- **RF03-A2** CPF (11 dígitos válidos) e matrícula únicos; duplicidade → `409`.
- **RF03-A3** A turma deve existir e não estar `CANCELADA` ou `FINALIZADA`.
- **RF03-A4** Coordenador só cadastra em turma do seu escopo.

**RF04 — Consulta**
- **RF04-A1** Listar com `busca`, `turmaId`, `cursoId`, `situacao`, `status`, paginado.
- **RF04-A2** Detalhe do aprendiz com CPF **sempre mascarado** (`•••.•••.•••-••`).
- **RF04-A3** Fora do escopo: detalhe → `403`; lista → itens omitidos.
- **RF04-A4** `situacao` é derivada (`ALOCADO`, `INDICADO`, `SEM_OPORTUNIDADE`) via `vw_aprendiz_situacao`, nunca digitada.

**RF07 — Informações acadêmicas**
- **RF07-A1** `PUT /aprendizes/{id}/academico` atualiza módulo, média e frequência atuais.
- **RF07-A2** Cada atualização **acrescenta** linha em `aprendiz_historico_academico`; o histórico nunca é sobrescrito.
- **RF07-A3** Média fora de 0–10 ou frequência fora de 0–100 → `400`.
- **RF07-A4** Dados incompletos são permitidos; o aprendiz aparece com `dadosIncompletos=true`.
- **RF07-A5** Atualização grava auditoria.
- **RF07-A6** `GET|PUT /aprendizes/{id}/notas` lê e atualiza as notas **por disciplina** (ex.: Programação Back-End, Programação Front-end, Implantação de banco de dados), de 0 a 10. Insumo da média relevante do matching (spec 004).
- **RF07-A7** As disciplinas pertencem a um curso; nota em disciplina inexistente → `400`.

**RF19 — Próximos da conclusão**
- **RF19-A1** `GET /aprendizes/proximos-conclusao?dias=90`: aprendizes `ATIVO` cuja turma termina entre hoje e hoje+`dias`, ordenados por data.
- **RF19-A2** Cada item traz `diasRestantes` (contagem regressiva) e a turma.
- **RF19-A3** Respeita o escopo. Janela padrão de 90 dias **[CONFIRMAR]**.

**Turmas**
- **RF04-A5** `GET /turmas`, `GET /turmas/{id}`; `PATCH /turmas/{id}` exige `TURMA_EDITAR`; `data_fim >= data_inicio`.

## 3. API
`GET|POST /aprendizes` · `GET|PATCH /aprendizes/{id}` · `GET|PUT /aprendizes/{id}/academico` · `GET /aprendizes/proximos-conclusao` · `GET /turmas` · `GET|PATCH /turmas/{id}` · `GET /unidades` · `GET /cursos`

## 4. Dados
`aprendiz`, `aprendiz_historico_academico`, `disciplina`, `aprendiz_nota`, `turma`, `curso`, `unidade`, `vw_aprendiz_situacao`. `aprendiz.classificacao_tecnica` foi removida (RF13-A3: vale a média global). **[DADOS]** não consta no DER: `aprendiz.foto_url`.

## 5. Dúvidas **[CONFIRMAR]**
Quem pode editar `status` do aprendiz (`INATIVO`, `DESLIGADO`); importação em lote de aprendizes.
