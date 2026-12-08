# SPEC 009 — Correções do administrador

**RFs:** RF23 · **Telas:** Detalhe da entrevista do aprendiz e detalhe da oportunidade (área do administrador) · **Depende de:** 000, 005, 007

## 1. Objetivo
O administrador vê tudo e corrige o que outro perfil registrou por engano, sem fazer o trabalho dos outros perfis (decisão do time, dez/2026). Exemplos: resultado de entrevista registrado errado e indicação feita para a vaga errada.

## 2. Regras
- Só quem tem `PROCESSO_CORRIGIR` (pela matriz da spec 000, só o administrador).
- Toda correção exige **motivo** (até 200 caracteres) e grava histórico com `motivo = CORRECAO_ADMINISTRADOR` e a justificativa (constituição, regra 5).
- A correção não cria indicação nem agenda entrevista: isso continua sendo do coordenador e do autor do processo.
- E-mail ao aprendiz só quando o administrador pedir (`notificarAprendiz = true`). Padrão: não envia, para não confundir quem já recebeu o e-mail errado.

## 3. Critérios de aceite
- **RF23-A1** `POST /admin/correcoes/entrevistas/{id}/resultado` só aceita entrevista `APROVADO` ou `REPROVADO`; agendada ou cancelada → `422`. Novo resultado igual ao atual → `422`. Sem motivo → `400`.
- **RF23-A2** Resultado `PENDENTE` volta a entrevista para `AGENDADA`, apaga o registro do resultado e a indicação volta para `EM_ENTREVISTA`. `REPROVADO` deixa a entrevista `REPROVADO` e a indicação `REPROVADA`.
- **RF23-A3** Ao tirar uma seleção (`APROVADO` → outro), as indicações anuladas por ela (RF16-A7) voltam ao status anterior e as entrevistas canceladas naquele momento voltam para `AGENDADA`, desde que a indicação não tenha mudado depois e a oportunidade dela continue `ABERTA`. A oportunidade da seleção desfeita volta para `ABERTA` se estava `FINALIZADA` e deixou de ter todas as vagas preenchidas.
- **RF23-A4** Ao virar seleção (`→ APROVADO`) valem as regras do registro normal: aprendiz já selecionado em outra vaga → `422`; oportunidade cancelada ou com as vagas preenchidas → `422`; finaliza a oportunidade se as vagas foram preenchidas e anula os outros processos do aprendiz (RF16-A7).
- **RF23-A5** A resposta informa o que mudou: status anterior e novo, indicações restauradas e anuladas, oportunidade reaberta e se o aprendiz foi avisado.
- **RF23-A6** `POST /admin/correcoes/indicacoes/{id}/desfazer` só aceita indicação `INDICADA` ou `EM_ENTREVISTA`; com resultado → `422` (corrigir antes para `PENDENTE`); já `RETIRADA` → `422`. A indicação vai para `RETIRADA` e as entrevistas `AGENDADA` dela viram `CANCELADA`.
- **RF23-A7** Sem `PROCESSO_CORRIGIR` → `403`.

## 4. Fora de escopo
- Corrigir dados de oportunidade, turma ou aprendiz (já existem as telas de edição de cada perfil).
- Desfazer alocação (contratação) do Gestor CTW.

## 5. Dados
Sem mudança no banco. Usa `entrevista`, `resultado_entrevista`, `indicacao`, `oportunidade` e `historico_processo`.
