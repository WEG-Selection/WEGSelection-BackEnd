# SPEC 005 — Indicações, entrevistas e alocação

**RFs:** RF14, RF15, RF16, RF17 · **Telas:** Aprendizes Aprovados, detalhe da vaga · **Depende de:** 003, 004

## 1. Objetivo
Registrar a decisão do coordenador, acompanhar a indicação até a entrevista, registrar o resultado e alocar o aprendiz aprovado.

## 2. Máquina de estados da indicação
```
INDICADA → EM_ENTREVISTA → APROVADA | REPROVADA
INDICADA | EM_ENTREVISTA → RETIRADA (cancelamento)
```
`APROVADA`, `REPROVADA` e `RETIRADA` são finais.

Um aprendiz pode ter várias indicações em aberto e entrevistas **simultâneas** em vagas diferentes. Quando é selecionado (`APROVADA`) em uma, as outras indicações em aberto viram `RETIRADA` automaticamente (RF16-A7). Alterado a pedido da stakeholder (Natália) em dez/2026; antes valia "uma entrevista por vez".

## 3. Critérios de aceite
**RF14 — Registro de indicação**
- **RF14-A1** `POST /oportunidades/{id}/indicacoes` com `aprendizId` → `201`; aprendiz passa a `INDICADO`.
- **RF14-A2** Oportunidade indisponível → `409`.
- **RF14-A3** Mesmo aprendiz já indicado (não retirado) na oportunidade → `409` (índice único parcial).
- **RF14-A4** Aprendiz não elegível (já indicado/alocado ou inativo) → `422`.
- **RF14-A5** Coordenador não atribuído à oportunidade ou aprendiz fora do escopo → `403`.
- **RF14-A6** Aprendiz inexistente ou oportunidade inexistente → `404`.
- **RF14-A8** A indicação guarda o **registro do momento**: perfil de pesos, score e composição por critério (com o status de cada requisito). Mudanças posteriores na vaga ou nas notas não alteram esse registro.
- **RF14-A7** `POST /indicacoes/{id}/cancelar` com `motivo` → `RETIRADA`; o aprendiz volta a `SEM_OPORTUNIDADE`.

**RF15 — Acompanhamento**
- **RF15-A1** `GET /indicacoes` com `oportunidadeId`, `aprendizId`, `status`, paginado e no escopo.
- **RF15-A2** `PATCH /indicacoes/{id}/status` só aceita transições da máquina; inválida → `422`.
- **RF15-A3** Cada mudança grava auditoria.

**RF16 — Entrevistas e resultados**
- **RF16-A1** `POST /indicacoes/{id}/entrevista` só com indicação `INDICADA`; uma entrevista por indicação; indicação → `EM_ENTREVISTA`.
- **RF16-A2** O status da entrevista é um enum fechado: `AGENDADA`, `APROVADO`, `REPROVADO` ou `CANCELADA` (só pela anulação do RF16-A7). Reagendamento altera data/local; os status finais são definidos pelo registro do resultado.
- **RF16-A3** `PUT /entrevistas/{id}/resultado` (`APROVADO`, `REPROVADO`, `PENDENTE`): `APROVADO` define status da entrevista `APROVADO` e indicação `APROVADA`; `REPROVADO` define status `REPROVADO` e indicação `REPROVADA`; `PENDENTE` mantém a entrevista `AGENDADA` e não muda a indicação.
- **RF16-A4** Resultado final não é alterado em silêncio: correção exige permissão e auditoria. **[CONFIRMAR]**
- **RF16-A5** Resultado só pode ser registrado em entrevista `AGENDADA`.
- **RF16-A6** Entrevistas simultâneas: outra entrevista do aprendiz ainda sem resultado, em outra vaga, **não** impede agendar uma nova. Continua valendo que aprendiz já aprovado em outra vaga não é entrevistado (`409`).
- **RF16-A7** Ao aprendiz ser selecionado (resultado `APROVADO` ou indicação `APROVADA` pela troca de status), as outras indicações dele em `INDICADA` ou `EM_ENTREVISTA` viram `RETIRADA` (observação e histórico com o motivo `SELECIONADO_EM_OUTRA_VAGA`) e as entrevistas `AGENDADA` delas viram `CANCELADA`.

**RF17 — Alocação**
- **RF17-A1** `POST /indicacoes/{id}/alocacao` só para indicação `APROVADA`; uma por indicação; aprendiz passa a `ALOCADO`.
- **RF17-A2** `PATCH /alocacoes/{id}` atualiza área, data, responsável e status (`ATIVA` → `ENCERRADA` | `CANCELADA`); encerrar/cancelar devolve o aprendiz a `SEM_OPORTUNIDADE`.
- **RF17-A3** Quando as vagas aprovadas igualam `quantidade_vagas`, a oportunidade vai a `FINALIZADA`. Conta como vaga aprovada a indicação `APROVADA` (resultado `APROVADO` na entrevista); a verificação ocorre ao registrar o resultado. Confirmado pelo time em 19/11/2026. Oportunidade `FINALIZADA` sai da listagem padrão e só aparece ao filtrar por status.

**Aprovados (telas)**
- **RF15-A4** `GET /aprovados` lista indicações `APROVADA` (título da vaga e nome do aprendiz) com filtros `busca`, `turmaId`, `cursoId`, `turno` e o 4º filtro **[CONFIRMAR]**; `GET /aprovados/{indicacaoId}` traz aprendiz, vaga, dados da contratação (CPF mascarado) e o bloco `porQueIndicado` (score, composição, requisitos, quem indicou e quando).

## 4. API
`POST /oportunidades/{id}/indicacoes` · `GET /indicacoes` · `PATCH /indicacoes/{id}/status` · `POST /indicacoes/{id}/cancelar` · `GET /entrevistas` · `POST /indicacoes/{id}/entrevista` · `PATCH /entrevistas/{id}` · `PUT /entrevistas/{id}/resultado` · `POST /indicacoes/{id}/alocacao` · `PATCH /alocacoes/{id}` · `GET /aprovados` · `GET /aprovados/{id}`

## 5. Dados
`indicacao`, `entrevista`, `resultado_entrevista`, `alocacao`, `uq_indicacao_ativa`, `vw_aprendiz_situacao`. O campo `entrevista.status` é persistido como texto (`varchar(30)`, sem restrição de valores no banco) com os valores do enum `StatusEntrevista`, incluindo `CANCELADA`; valores anteriores devem ser normalizados pelo script `docs/sql/normalizar_status_entrevista_enum.sql`. Já no DER: `indicacao.perfil_pesos` e `composicao_score` (jsonb). **[DADOS]** não consta no DER: empresa/estabelecimento e responsável da vaga (spec 003).

## 6. Fora de escopo
Notificações (entrevista, aprendiz, Recepção CTW, coordenador): a spec apenas **emite eventos de domínio** (`IndicacaoRegistrada`, `EntrevistaAgendada`, `ResultadoRegistrado`, `AlocacaoCriada`) para uma spec futura.
