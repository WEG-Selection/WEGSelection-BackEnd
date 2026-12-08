# SPEC 008 — Aprendizes do autor do processo

**RFs:** RF22 · **Telas:** Aprendizes (autor do processo) com painel lateral · **Depende de:** 001, 002, 005

## 1. Objetivo
Dar ao autor do processo (hoje o Emerson) uma visão de todos os aprendizes que estão para se formar, de todos os cursos, para que ele saiba quem precisa ser encaminhado a uma vaga. Pedido da stakeholder (Natália) em dez/2026.

## 2. Regras
- Entra quem está `ATIVO` e se forma entre hoje e os próximos **120 dias** (mesma janela da indicação). Quem se forma depois não aparece; selecionados continuam aparecendo.
- Sem recorte por turma: o autor do processo vê todos os cursos. O coordenador, se usar a rota, vê só os cursos do escopo dele (constituição, regra 2).
- O autor **não vê notas**, CPF nem o texto das conversas (constituição, regra 4). Vê só nomes e contagens das competências. **Exceção validada com a Natália (dez/2026):** a última conversa com o título "Vagas de interesse", com o texto completo (RF22-A6).
- Só leitura: a rota não grava nada.

## 3. Situação no processo (calculada, não gravada)
Vale a primeira que se aplica:

| Situação | Quando |
|---|---|
| `SELECIONADO` | tem indicação `APROVADA` |
| `EM_ENTREVISTA` | tem indicação `EM_ENTREVISTA` (entrevista sem resultado) |
| `INDICADO` | tem indicação `INDICADA` |
| `NAO_SELECIONADO` | só tem indicações `REPROVADA` (e/ou `RETIRADA`) |
| `DISPONIVEL` | nunca foi indicado, ou só tem indicações `RETIRADA` |

## 4. Critérios de aceite
- **RF22-A1** `GET /aprendizes/proximos-formatura` → `200` com os aprendizes `ATIVO` que se formam entre hoje e hoje + 120 dias, ordenados pela formatura mais próxima e depois pelo nome; cada um com matrícula, nome, curso, turma (informativa), data de formatura e dias que faltam.
- **RF22-A2** Cada aprendiz traz a `situacao` calculada pela tabela da seção 3 e o número de `entrevistasPendentes` (entrevistas `AGENDADA`).
- **RF22-A3** Cada aprendiz traz as `areasInteresse` ativas e as `competencias` marcadas nas conversas, com a quantidade de conversas que marcaram cada uma, da mais marcada para a menos marcada. O texto das conversas não é devolvido.
- **RF22-A4** Cada aprendiz traz o `historico`: cada indicação com oportunidade (título e área), status, data e, se houver, a entrevista (data/hora e status), da mais recente para a mais antiga.
- **RF22-A5** Exige `APRENDIZ_VISUALIZAR`; sem permissão → `403`. Coordenador recebe só os cursos do escopo dele.
- **RF22-A6** *(validado com a Natália em dez/2026)* Cada aprendiz traz `conversaVagasInteresse`: a conversa mais recente com o assunto "Vagas de interesse" ou "Vagas Interesse" (sem diferença de maiúsculas e espaços nas pontas), com o texto completo, com data e texto; `null` se não houver. É a única conversa cujo texto sai nesta rota.

## 5. Fora de escopo (por enquanto)
- Sugestão do autor ao coordenador: vetada pela stakeholder (dez/2026), não será feita.
- Posição do aprendiz no ranking para o autor (sem mostrar a nota): ideia da Natália, sem prioridade.

## 6. Dados
Sem mudança no banco: usa `aprendiz`, `turma`, `curso`, `aprendiz_area_interesse`, `indicacao`, `entrevista`, `oportunidade`, `conversa` e `conversa_tag`.
