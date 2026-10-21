# SPEC 002 — Conversas e interesses

**RFs:** RF05, RF06 · **Depende de:** 000, 001 · **Alimenta:** 004 (evidências do matching)

## 1. Objetivo
Registrar e consultar o histórico de conversas com o aprendiz, marcando **competências** (tags) que servem de evidência no matching, e manter as áreas de interesse.

## 2. Critérios de aceite
**RF05 — Registro**
- **RF05-A1** `POST /aprendizes/{id}/conversas` com `conteudo` obrigatório, `assunto` opcional e `competencias` opcional (lista de ids do catálogo); autor = usuário logado.
- **RF05-A2** Competência fora do catálogo → `400`. O catálogo é **fixo e mantido pelo time** (migração/seed); o coordenador não cria tags.
- **RF05-A3** Conversa é imutável: sem edição nem exclusão; correção é nova conversa. **[CONFIRMAR]**
- **RF05-A4** Coordenador só registra para aprendiz do seu escopo; sem `CONVERSA_CRIAR` → `403`.
- **RF05-A5** `conteudo` vazio ou acima de 5000 caracteres → `400`. **[CONFIRMAR]** limite

**RF06 — Consulta**
- **RF06-A1** `GET /aprendizes/{id}/conversas` paginado, mais recentes primeiro, com filtro por período e por competência.
- **RF06-A2** Aprendiz sem histórico → `200` com lista vazia.
- **RF06-A3** Sem `CONVERSA_VISUALIZAR` → `403`; fora do escopo → `403`.

**Competências e interesses**
- **RF05-A6** `GET /competencias` lista o catálogo (ex.: Comunicativo, Proativo, Liderança), cada uma com sinônimos usados na busca por palavra-chave do matching.
- **RF05-A8** Competência inativa (`ativo=false`) não pode ser usada em conversas novas (`400`), mas continua aparecendo nas conversas antigas.
- **RF05-A9** O catálogo inicial de competências é carregado por migração (dado de referência, não fictício) e mantido pelo time; não há endpoint de cadastro.
- **RF05-A7** `GET /areas-interesse` e `PUT /aprendizes/{id}/interesses` (substitui o conjunto; exige `APRENDIZ_EDITAR`).

## 3. Regras
- Evidência de competência = conversa **marcada** com a tag **ou** texto que contém a palavra ou um sinônimo (busca de texto em português). A tag manual vale como evidência; a busca complementa conversas antigas.
- Busca por palavra não entende negação ("não é comunicativo" também casa), por isso o trecho é mostrado ao coordenador, que valida.
- Texto livre pode conter dado sensível: só aparece a quem tem `CONVERSA_VISUALIZAR`.

## 4. API
`GET|POST /aprendizes/{id}/conversas` · `GET /competencias` · `GET /areas-interesse` · `PUT /aprendizes/{id}/interesses`

## 5. Dados
`conversa`, `competencia_tag` (colunas `nome`, `sinonimos text[]`, `ativo`), `conversa_tag`, `area_interesse`, `aprendiz_area_interesse`. Índice GIN em `to_tsvector('portuguese', conteudo)`.
