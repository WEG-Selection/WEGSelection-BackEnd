# SPEC 000 — Login, perfis e permissões

**RFs:** RF01, RF02 · **Telas:** Login, Configuração de Usuários, Permissões do usuário (somente leitura) · **Depende de:** constituição (regras 2 e 3)

## 1. Objetivo
Autenticar usuários, gerenciar colaboradores e controlar o que cada um pode fazer (permissões do **perfil**) e ver (escopo por unidade e turmas).

## 2. Decisões fechadas
- **Um perfil por usuário** (`usuario.role`): `COORDENADOR`, `AUTOR_PROCESSO`, `GESTAO_CTW`, `ADMINISTRADOR`.
- **Permissões fixas por perfil**, definidas em **um único lugar do código** (matriz abaixo). Sem exceções individuais por usuário e sem tabelas de permissão.
- O código verifica o **código da permissão** (ex.: `INDICACAO_CRIAR`), nunca o nome do perfil.
- A tela de permissões do usuário passa a ser **somente leitura**: mostra o que o perfil do usuário permite.

## 3. Critérios de aceite
**RF01 — Autenticação**
- **RF01-A1** Dado credenciais válidas de usuário ativo, quando faz login, então recebe token com expiração e seu perfil e permissões.
- **RF01-A2** Senha errada, e-mail inexistente ou usuário inativo → `401` com a **mesma** mensagem genérica.
- **RF01-A3** `GET /auth/me` devolve o usuário logado com `id`, `nome`, `perfil` (o `role`), `permissoes` (calculadas na hora pela matriz perfil → permissões) e `escopo` (`unidadeId` e `turmaIds` do usuário); o front monta menu e botões a partir dele. Nunca devolve senha, hash nem token. Sem token válido ou para usuário inexistente/inativo → `401` genérico, sem detalhe do motivo.
- **RF01-A4** Logout invalida o token até expirar. **[CONFIRMAR]** (ou apenas descarte no cliente)
- **RF01-A5** Senha guardada só como hash (BCrypt); nunca aparece em resposta ou log.
- **RF01-A6** O token leva só o id do usuário; perfil e permissões são lidos do banco a cada requisição, então a troca de perfil vale imediatamente.

**RF02 — Gerenciamento de usuários**
- **RF02-A1** Listar colaboradores com `busca` (nome, e-mail, matrícula), `role` e `ativo`, paginado.
- **RF02-A2** Criar colaborador: nome, e-mail único, matrícula única, `role`, `unidadeId` e, para coordenador, `turmaIds`. Duplicidade → `409`.
- **RF02-A3** Desativar em vez de excluir: desativado não faz login e o histórico é preservado.
- **RF02-A4** `GET /usuarios/{id}/permissoes` devolve as permissões do perfil do usuário, agrupadas nos blocos da tela (somente leitura).
- **RF02-A5** Trocar o perfil (`PATCH /usuarios/{id}` com `role`) grava auditoria (quem, quando, antes, depois).
- **RF02-A6** Escopo do coordenador: a unidade do usuário (`usuario.unidade_id`) e suas turmas (`usuario_turma`); o curso é derivado das turmas. Sem turmas, não vê dados de aprendiz.
- **RF02-A7** Não é possível rebaixar nem desativar o **último `ADMINISTRADOR` ativo** → `422`.
- **RF02-A8** Sem permissão → `403`; fora do escopo → `403`.

## 4. Matriz perfil → permissões (padrão proposto **[CONFIRMAR]**)
`ADMINISTRADOR` tem todas. Referência da tela de exemplo: a coordenadora tinha marcado só o bloco Aprendizes.

| Permissão | Coord. | Autor | Gestão |
|---|:-:|:-:|:-:|
| `APRENDIZ_VISUALIZAR` | ✔ | ✔ | ✔ |
| `ACADEMICO_VISUALIZAR` | ✔ | | |
| `CONVERSA_VISUALIZAR` | ✔ | | |
| `CONVERSA_CRIAR` | ✔ | | |
| `APRENDIZ_EDITAR` | ✔ | | |
| `RANKING_VISUALIZAR` | ✔ | | |
| `TURMA_EDITAR` | ✔ | | |
| `INDICACAO_VISUALIZAR` | ✔ | ✔ | ✔ |
| `INDICACAO_CRIAR` | ✔ | | |
| `INDICACAO_ALTERAR_STATUS` | | ✔ | |
| `INDICACAO_CANCELAR` | ✔ | | |
| `OPORTUNIDADE_VISUALIZAR` | ✔ | ✔ | ✔ |
| `OPORTUNIDADE_CRIAR` | | ✔ | |
| `OPORTUNIDADE_EDITAR` | | ✔ | |
| `OPORTUNIDADE_ALTERAR_STATUS` | | ✔ | |
| `CANDIDATOS_VISUALIZAR` | ✔ | | |
| `ENTREVISTA_VISUALIZAR` | ✔ | ✔ | |
| `ENTREVISTA_CRIAR` | | ✔ | |
| `ENTREVISTA_EDITAR` | | ✔ | |
| `RESULTADO_REGISTRAR` | | ✔ | |
| `ALOCACAO_CRIAR` (criar e atualizar) | | | ✔ |
| `APROVADOS_VISUALIZAR` | | | ✔ |
| `INDICADORES_VISUALIZAR` | ✔ | ✔ | ✔ |
| `HISTORICO_VISUALIZAR` | | | ✔ |
| `USUARIO_GERENCIAR` | | | |

## 5. API
`POST /auth/login` · `POST /auth/logout` · `GET /auth/me` · `GET|POST /usuarios` · `GET|PATCH /usuarios/{id}` · `PUT /usuarios/{id}/escopo` · `GET /usuarios/{id}/permissoes` · `GET /perfis` (perfis e suas permissões)

## 6. Dados
**No DER:** `usuario` (com `role` e `unidade_id`) e `usuario_turma`. A matriz de permissões fica no código, sem tabela.
**[DADOS]** não constam no DER: `usuario.foto_url`, `usuario.ultimo_acesso`.

## 7. Dúvidas **[CONFIRMAR]**
Campos do formulário "Novo Colaborador"; senha inicial gerada ou convite por e-mail; login por e-mail, matrícula ou SSO; expiração do token; o que representa a data na lista de usuários; a matriz acima.
