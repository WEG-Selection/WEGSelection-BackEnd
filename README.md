# WEG Selection — Back-end (WEGSelection-BackEnd)

O **WEG Selection** é o sistema de **seleção e alocação de aprendizes** do CentroWEG, desenvolvido como Projeto Integrador do curso de Informática para Internet. Ele reúne num só lugar os dados dos aprendizes, as oportunidades das áreas da WEG, as indicações, as entrevistas e as alocações. O sistema **sugere** os candidatos mais compatíveis com cada vaga, e **quem decide é o coordenador**: nenhuma indicação é feita automaticamente.

O sistema é dividido em dois repositórios:

| Repositório | O que contém |
|---|---|
| [WEGSelection-BackEnd](https://github.com/WEG-Selection/WEGSelection-BackEnd) | API REST (Java + Spring Boot) e o ambiente Docker que sobe o sistema inteiro |
| [WEGSelection-Frontend](https://github.com/WEG-Selection/WEGSelection-Frontend) | Interface web (Next.js) |

**Este repositório é o back-end:** a API REST que guarda os dados, aplica as regras de negócio, calcula o ranking de candidatos e envia os e-mails.

## Sumário

1. [Rodar o sistema completo (Docker)](#1-rodar-o-sistema-completo-docker)
2. [Usuários de teste](#2-usuários-de-teste)
3. [Perfis e fluxo do processo](#3-perfis-e-fluxo-do-processo)
4. [Desenvolvimento](#4-desenvolvimento)
5. [Variáveis de ambiente](#5-variáveis-de-ambiente)
6. [Tecnologias e estrutura](#6-tecnologias-e-estrutura)
7. [API](#7-api)
8. [Produção](#8-produção)
9. [Problemas comuns](#9-problemas-comuns)
10. [Equipe](#10-equipe)

## 1. Rodar o sistema completo (Docker)

É o jeito recomendado para usar ou testar o sistema. Sobe o banco PostgreSQL, a API, o front-end e uma caixa de e-mail de teste de uma vez. **Não precisa de Java, Node nem de nenhuma senha**, só do [Docker Desktop](https://www.docker.com/products/docker-desktop/) instalado. **Não precisa baixar o repositório do front:** ele já vem pronto como imagem do Docker Hub.

### Jeito mais fácil (Windows): `iniciar.cmd`

1. Baixe este repositório de um destes jeitos:
   - **Com Git:**

     ```bash
     git clone https://github.com/WEG-Selection/WEGSelection-BackEnd.git
     ```

   - **Sem Git:** nesta página do GitHub, clique em **Code > Download ZIP** e extraia o arquivo (botão direito > **Extrair tudo...**).

2. Abra a pasta `WEGSelection-BackEnd` e dê **dois cliques em `iniciar.cmd`**. Ele faz tudo sozinho:
   - abre o Docker Desktop, se estiver fechado;
   - libera as portas 3000, 8080 e 8025, parando o que estiver nelas;
   - sobe o banco, a API, o front-end e o Mailpit;
   - completa o banco com os [dados de demonstração](#dados-de-demonstração) (só na primeira vez em cada banco);
   - abre o navegador quando o sistema estiver pronto.

3. Na primeira vez leva alguns minutos (a API é compilada e o banco é restaurado). Depois, entre com um dos [usuários de teste](#2-usuários-de-teste).

### Pelo terminal (qualquer sistema)

```bash
git clone https://github.com/WEG-Selection/WEGSelection-BackEnd.git
cd WEGSelection-BackEnd
docker compose -f docker/docker-compose.dev.yml up -d --build
```

Aguarde alguns minutos e abra **http://localhost:3000**. Por esse caminho, as portas não são liberadas automaticamente (veja [Porta ocupada](#porta-ocupada)) e os [dados de demonstração](#dados-de-demonstração) não entram sozinhos. Com a API no ar, aplique-os com:

```bash
docker cp docker/dev/dados-demonstracao.sql weg_dev_db:/tmp/dados-demonstracao.sql
docker exec weg_dev_db psql -U weg -d weg_selection -v ON_ERROR_STOP=1 -q -f /tmp/dados-demonstracao.sql
```

### Endereços

| Serviço | Endereço no seu computador |
|---|---|
| Aplicação (front-end) | http://localhost:3000 |
| API | http://localhost:8080/api/v1 |
| Swagger UI (documentação da API) | http://localhost:8080/swagger-ui.html |
| Saúde da API e do banco (`UP`/`DOWN`) | http://localhost:8080/actuator/health |
| Mailpit (e-mails enviados pelo sistema) | http://localhost:8025 |

O banco local é criado a partir do backup [`database/backup/weg_selection.backup`](database/backup/) e preparado pelos scripts de [`docker/initdb/`](docker/initdb/) e [`docker/dev/`](docker/dev/). A configuração fica em [`docker/.env.dev`](docker/.env.dev), com valores que só valem para esse banco local e descartável. Os e-mails do sistema **não saem do computador**: aparecem no Mailpit.

Comandos úteis (rode na raiz do repositório):

```bash
docker compose -f docker/docker-compose.dev.yml logs -f backend   # ver os logs da API
docker compose -f docker/docker-compose.dev.yml down              # parar (os dados continuam salvos)
docker compose -f docker/docker-compose.dev.yml down -v           # parar e apagar o banco (volta ao backup)
```

### Porta ocupada

O `iniciar.cmd` resolve sozinho: ele para os containers e tenta encerrar os programas que estiverem usando as portas 3000, 8080 ou 8025 antes de subir o sistema.

Algumas portas não podem ser liberadas: um serviço do Windows (o **Grafana**, por exemplo, usa a 3000), um programa de outro usuário quando falta permissão de administrador, ou uma porta reservada pelo Windows. Nesses casos o `iniciar.cmd` usa **a próxima porta livre** (por exemplo, `http://localhost:3001`), avisa na janela qual porta escolheu e abre o navegador no endereço certo. Ele não encerra nem desinstala nada que você precise.

Pelo `docker compose`, dá para escolher outras portas com as variáveis `PORTA_FRONT`, `PORTA_API` e `PORTA_EMAIL`:

```bash
$env:PORTA_FRONT=3100; $env:PORTA_API=8180; docker compose -f docker/docker-compose.dev.yml up -d --build   # PowerShell
PORTA_FRONT=3100 PORTA_API=8180 docker compose -f docker/docker-compose.dev.yml up -d --build               # Bash
```

Trocar essas portas não exige mudança no código: entre os containers, o front sempre acessa `backend:8080` e a API sempre acessa `db:5432`.

### Imagens

A API é compilada a partir deste repositório a cada subida (`--build`), pelo [`Dockerfile`](Dockerfile) da raiz (detalhes em [Containerização](#containerização)). O front-end só sobe quando a API está *healthy*, ou seja, quando ela já responde e está conectada ao banco. O front-end vem da imagem [`miguelsebastiana/weg-frontend`](https://hub.docker.com/r/miguelsebastiana/weg-frontend) no Docker Hub. Para publicar uma versão nova do front, na pasta `weg-selection-frontend` do repositório do front:

```bash
docker build -t miguelsebastiana/weg-frontend:latest .
docker push miguelsebastiana/weg-frontend:latest
```

## 2. Usuários de teste

O ambiente Docker troca os usuários do backup por usuários fictícios, todos com a senha **`Dev@2026`**. O login é feito pelo e-mail.

| Perfil | E-mail |
|---|---|
| `ADMINISTRADOR` | admin.dev@weg.net |
| `COORDENADOR` | coordenador1@weg.dev (também coordenador2 e coordenador3) |
| `AUTOR_PROCESSO` | autor@weg.dev |
| `GESTAO_CTW` | gestao@weg.dev |

Para ver o fluxo completo:

1. Entre como **autor** e cadastre uma oportunidade.
2. Entre como **coordenador**, abra a oportunidade, veja o ranking de candidatos e indique um aprendiz.
3. Volte ao **autor**, agende a entrevista e registre o resultado.
4. Entre como **gestão** e registre a alocação do aprendiz aprovado.

Os e-mails de cada etapa aparecem no Mailpit (http://localhost:8025).

### Dados de demonstração

O `iniciar.cmd` completa o banco local com dados fictícios para mostrar todas as funcionalidades. O script é [`docker/dev/dados-demonstracao.sql`](docker/dev/dados-demonstracao.sql): roda uma vez por banco e nunca no Neon.

| O que entra | Onde ver |
|---|---|
| Turmas novas: **MI-78** (ativa, 15 aprendizes), **MA-78** (planejada) e **ME-75** (finalizada) | Turmas |
| Notas por matéria de todos os aprendizes | Detalhe do aprendiz e ranking da turma |
| Requisitos técnicos e comportamentais em todas as vagas abertas, com prazo futuro | Ranking de candidatos da vaga (como coordenador) |
| Vagas novas de Química e Elétrica, e uma vaga cancelada | Oportunidades |
| Entrevistas agendadas, aprovadas e reprovadas, indicação retirada, aprovado aguardando alocação e alocação ativa | Indicações, entrevistas, aprovados e painel |
| Conversas com competências e histórico de cada etapa | Detalhe do aprendiz e histórico |

As datas são relativas ao dia em que o script roda: as turmas que terminariam logo passam a terminar daqui a 90 dias, para que os aprendizes possam ser indicados.

Para começar de novo com o banco original, zere o banco (`docker compose -f docker/docker-compose.dev.yml down -v`) e rode o `iniciar.cmd`.

## 3. Perfis e fluxo do processo

| Perfil | O que pode fazer |
|---|---|
| `ADMINISTRADOR` | Tudo o que os outros perfis fazem, mais o gerenciamento de usuários e o painel de problemas (falhas de login e de e-mail, pendências) |
| `COORDENADOR` | Consulta e edita os aprendizes e as turmas que coordena, registra conversas, vê o ranking de candidatos, indica e retira indicações |
| `AUTOR_PROCESSO` | Cadastra e altera oportunidades, agenda entrevistas, registra resultados e acompanha o status das indicações |
| `GESTAO_CTW` | Acompanha indicadores, consulta os aprovados e registra a alocação |

As permissões de cada perfil ficam em [`MatrizPermissoes`](src/main/java/com/example/WEG_Selection/acesso/service/MatrizPermissoes.java). Além da permissão, vale o **escopo**: o coordenador só vê os aprendizes das turmas que ele coordena, e a gestão só vê as turmas em que é gestora.

O processo segue esta ordem:

```
AUTOR_PROCESSO  cadastra a oportunidade                  → oportunidade ABERTA
COORDENADOR     consulta o ranking e indica o aprendiz   → indicação INDICADA
AUTOR_PROCESSO  agenda a entrevista                      → indicação EM_ENTREVISTA
AUTOR_PROCESSO  registra o resultado                     → indicação APROVADA ou REPROVADA
GESTAO_CTW      registra a alocação do aprovado          → alocação ATIVA
```

Uma indicação pode ser **retirada** enquanto está `INDICADA` ou `EM_ENTREVISTA`. Depois de `APROVADA`, `REPROVADA` ou `RETIRADA`, ela não muda mais.

**Ranking de candidatos (matching):** para cada oportunidade, o sistema calcula um score de 0 a 100 com as notas das disciplinas exigidas, a média global e as evidências das conversas registradas. Os pesos vêm do perfil escolhido na vaga (`EQUILIBRADO` ou `FOCO_DESEMPENHO`). O cálculo é determinístico e explicável, sem IA. Um requisito **obrigatório** com nota abaixo do mínimo elimina o aprendiz. Falta de nota ou de registro **não** elimina: falta de registro não é falta de competência.

Regras do processo:

- Só é possível indicar em oportunidade `ABERTA` e dentro do prazo de indicação.
- O mesmo aprendiz não pode ser indicado duas vezes para a mesma vaga, nem mesmo em requisições simultâneas: um índice único no banco garante isso.
- Um aprendiz só pode ser aprovado em uma vaga e só pode ter uma entrevista agendada por vez.
- Só é possível alocar aprendiz de indicação `APROVADA`, e cada indicação tem no máximo uma alocação.
- Aparecem como elegíveis para indicação os aprendizes ativos com fim de curso nos próximos 120 dias.
- A criação de indicações, as trocas de status do acompanhamento, as mudanças de status das oportunidades e as alocações ficam registradas no histórico, com quem fez e quando.
- Excluir um usuário apenas o desativa (o histórico é preservado). O último administrador ativo não pode ser desativado nem rebaixado.
- Novos usuários recebem um e-mail de boas-vindas e criam a própria senha pelo "Esqueci minha senha".

## 4. Desenvolvimento

Para alterar o código, rode a API pelo Maven (ou pelo IntelliJ) ligada ao banco do Neon.

**Pré-requisitos:** JDK 21 (confira com `java -version`) e Git. O Maven não precisa ser instalado, porque o projeto já traz o wrapper (`mvnw`).

1. Clone o repositório e entre na pasta:

   ```bash
   git clone https://github.com/WEG-Selection/WEGSelection-BackEnd.git
   cd WEGSelection-BackEnd
   ```

2. Crie o arquivo `docker/.env` a partir do exemplo e preencha os valores. Peça a URL, o usuário e a senha do Neon para a equipe. Esse arquivo não vai para o Git.

   ```bash
   copy docker\.env.example docker\.env     # Windows (CMD)
   cp docker/.env.example docker/.env       # Linux, macOS ou Git Bash
   ```

3. Carregue as variáveis e rode a API:

   ```powershell
   # Windows (PowerShell)
   Get-Content docker/.env | Where-Object { $_ -match '^\s*[^#].*=' } | ForEach-Object { $n, $v = $_ -split '=', 2; Set-Item "env:$($n.Trim())" $v.Trim() }
   .\mvnw.cmd spring-boot:run
   ```

   ```bash
   # Linux, macOS ou Git Bash
   set -a; source docker/.env; set +a
   ./mvnw spring-boot:run
   ```

   No IntelliJ, cadastre as mesmas variáveis em *Run > Edit Configurations > Environment variables*.

4. Quando aparecer `Started WegSelectionApplication`, a API estará em **http://localhost:8181/api/v1**. Fora do Docker a porta padrão é a **8181**; dá para trocar com `SERVER_PORT`.

Para usar a interface junto, rode o front pelo Node seguindo o [WEGSelection-Frontend](https://github.com/WEG-Selection/WEGSelection-Frontend), apontando para a API na porta 8181.

Comandos (no PowerShell do Windows, troque `./mvnw` por `.\mvnw.cmd`):

| Comando | O que faz |
|---|---|
| `./mvnw clean test` | Roda os testes (usam H2 em memória, não precisam do banco) |
| `./mvnw clean verify` | Testes + verificação de cobertura mínima de 50% das linhas (JaCoCo), o mesmo que o CI roda |
| `./mvnw test -Pnao-conformidades` | Roda só os testes que reproduzem não conformidades abertas (falham de propósito) |
| `docker build -t weg-selection-backend .` | Gera a imagem Docker da API localmente |

São 85 classes de teste e 619 casos executados: unitários dos services (Mockito), contrato dos controllers e integração com H2, incluindo cenários de concorrência. O CI ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)) roda a cada push ou pull request para `main` e `develop`.

**Fluxo de trabalho da equipe:**

- Cada funcionalidade tem uma spec em [`specs/`](specs/) com requisitos e critérios de aceite (SDD), e cada critério vira pelo menos um teste.
- O contrato da API ([`specs/openapi.yaml`](specs/openapi.yaml)) é combinado entre back-end e front-end **antes** de implementar.
- Uma branch por funcionalidade, com Pull Request revisado por outra pessoa.
- Só dados **fictícios** no repositório.

## 5. Variáveis de ambiente

Fora do Docker, ficam no arquivo `docker/.env` (veja o [`docker/.env.example`](docker/.env.example)). Esse arquivo não vai para o Git. No ambiente Docker, o [`docker/.env.dev`](docker/.env.dev) já define todas.

| Variável | Quando usar | Descrição |
|---|---|---|
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | Sempre | Endereço e acesso do PostgreSQL (Neon ou o banco local do Docker) |
| `JWT_SECRET` | Sempre | Chave que assina os tokens de login (pelo menos 32 caracteres) |
| `SERVER_PORT` | Opcional | Porta da API (padrão `8181`; o Docker usa `8080`) |
| `SPRING_PROFILES_ACTIVE`, `DEV_ADMIN_PASSWORD` | Só desenvolvimento | Com o perfil `dev`, cria ou redefine o usuário `admin.dev@weg.net` com essa senha |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | Opcional | Padrão `validate` (só confere o schema); o ambiente Docker usa `update` |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | Opcional | Conta do Gmail que envia os e-mails; vazio faz os e-mails falharem sem derrubar a API |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT` | Opcional | Outro servidor SMTP (o Docker usa o Mailpit) |
| `FRONTEND_URL` | Opcional | Link do sistema usado nos e-mails (padrão `http://localhost:3000`) |
| `CORS_ORIGENS` | Opcional | Origens do front que podem chamar a API, separadas por vírgula (padrão `http://localhost:3000`) |
| `SWAGGER_HABILITADO` | Opcional | `true` (padrão) liga o Swagger; use `false` em produção |
| `LOGIN_MAX_TENTATIVAS`, `LOGIN_JANELA_MINUTOS` | Opcional | Limite de tentativas de login (padrão 5 tentativas em 15 minutos) |
| `NOTIFICACOES_EMAIL_CONTATO`, `RECEPCAO_NOME_1`, `RECEPCAO_EMAIL_1`, `RECEPCAO_NOME_2`, `RECEPCAO_EMAIL_2` | Opcional | Contatos exibidos nos e-mails |

## 6. Tecnologias e estrutura

- Java 21 e Spring Boot 4.1
- Spring Security com JWT (jjwt) e senhas com BCrypt
- Spring Data JPA (Hibernate)
- PostgreSQL (Neon na nuvem, PostgreSQL 18 no Docker) e H2 (só nos testes)
- Swagger UI (springdoc) e contrato OpenAPI em [`specs/openapi.yaml`](specs/openapi.yaml)
- Lombok, Jakarta Validation e Java `record` nos DTOs
- JUnit 5, Mockito e JaCoCo
- Docker e Docker Compose (build multi-stage)

A API é um **monólito em camadas organizado por funcionalidade** (*package-by-feature*): cada pasta é um assunto do negócio e, dentro dela, ficam as camadas `controller`, `dto`, `mapper`, `model`, `repository` e `service`. O que é comum a todos os módulos fica em `compartilhado/`.

```
src/main/java/com/example/WEG_Selection/
├── acesso/         Perfis e matriz de permissões
├── admin/          Painel do administrador (usuários com problema, falhas, pendências)
├── alocacao/       Alocação dos aprendizes aprovados
├── aprendiz/       Aprendizes, notas, importação por planilha e ranking da turma
├── auth/           Login, JWT, logout e recuperação de senha
├── conversa/       Conversas de acompanhamento e competências
├── curso/          Cursos
├── disciplina/     Disciplinas dos cursos
├── entrevista/     Agendamento e resultado das entrevistas
├── indicacao/      Indicações, acompanhamento e aprovados
├── indicador/      Indicadores e painéis do processo
├── interesse/      Áreas de interesse dos aprendizes
├── matching/       Ranking de candidatos por oportunidade
├── notificacao/    Envio de e-mails
├── oportunidade/   Oportunidades e requisitos
├── turma/          Turmas
├── unidade/        Unidades
├── usuario/        Usuários e fotos de perfil
└── compartilhado/  Segurança, escopo, histórico, exceções e configurações
```

Outras pastas do repositório:

| Pasta | O que contém |
|---|---|
| [`specs/`](specs/) | Especificações por funcionalidade (000 a 007) e o contrato da API |
| [`docs/`](docs/) | DER, relatório de homologação e scripts SQL para aplicar manualmente |
| [`docker/`](docker/) | Compose de desenvolvimento e de produção, scripts do banco local e `iniciar-dev.ps1` |
| [`database/backup/`](database/backup/) | Backup usado para criar o banco local |

### Como as camadas funcionam

| Camada | Faz | Não faz |
|---|---|---|
| **Controller** | Recebe o HTTP, valida a entrada (`@Valid`), confere a **permissão** (`@PreAuthorize`) e devolve DTO com o status HTTP certo (por exemplo, `201` na criação) | Regra de negócio |
| **Service** | Regras de negócio, transições de status, **escopo dos dados** e transações (`@Transactional`, `readOnly` nas leituras) | Montar resposta HTTP |
| **Mapper** | Converte entidade em DTO (classes `@Component`, sem MapStruct) | Acessar o banco |
| **Repository** | Consultas com Spring Data JPA; `JOIN FETCH`/`@EntityGraph` onde a tela precisa das associações (evita N+1) | Regra de negócio |
| **Model** | Entidades JPA (relações `LAZY`, enums gravados como texto) | Ser devolvida pela API |

A autorização acontece em **duas etapas**:

1. **Permissão, no Controller:** cada rota tem `@PreAuthorize("hasAuthority('...')")`. O perfil do usuário vira uma lista de permissões na [`MatrizPermissoes`](src/main/java/com/example/WEG_Selection/acesso/service/MatrizPermissoes.java), a fonte única dessa regra.
2. **Escopo, no Service:** o [`EscopoService`](src/main/java/com/example/WEG_Selection/compartilhado/escopo/service/EscopoService.java) confere se aquele dado é do usuário. Por exemplo, o coordenador só acessa aprendizes das turmas dele. Fora do escopo, a resposta é `403`.

Outras decisões:

- **Erros** são tratados num só lugar ([`GlobalHandlerException`](src/main/java/com/example/WEG_Selection/compartilhado/exception/GlobalHandlerException.java)), que devolve `ProblemDetail` (`application/problem+json`, RFC 9457) sem stack trace.
- **`open-in-view: false`:** todo carregamento do banco acontece dentro da transação do Service.
- **Banco sem Flyway:** o schema muda por scripts em [`docs/sql/`](docs/sql/), aplicados manualmente no Neon. O Hibernate roda com `ddl-auto=validate` e só confere se as entidades batem com as tabelas. No Docker local, o banco vem do backup e dos scripts de [`docker/initdb/`](docker/initdb/).
- **Testes** com JUnit 5, Mockito, MockMvc e H2 (perfil `test`, sem Testcontainers). O `./mvnw verify` falha se a cobertura de linhas ficar abaixo de 50% (JaCoCo).

**Limitações conhecidas:**

- As regras de camadas são seguidas por convenção e revisão de código. Ainda não há teste automático de arquitetura (ArchUnit).
- Os módulos **não são isolados**: alguns Services leem repositórios de outros módulos. É um monólito organizado por funcionalidade, não um monólito modular com contratos entre módulos. O caso mais visível é o painel do administrador ([`AdminDashboardService`](src/main/java/com/example/WEG_Selection/admin/service/AdminDashboardService.java)), que lê sete repositórios e faz parte dos cálculos em memória.

## 7. API

Todas as rotas ficam sob `/api/v1`. A lista completa, com exemplos, está no **Swagger UI** (http://localhost:8080/swagger-ui.html).

O login (`POST /auth/login`) recebe o e-mail em `email` e a senha em `senha`:

```json
{ "email": "admin.dev@weg.net", "senha": "Dev@2026" }
```

Se der certo (200), a resposta traz o `token` (JWT, válido por 60 minutos). As demais rotas exigem o token no cabeçalho `Authorization: Bearer <token>`, exceto o `GET /actuator/health` (fora do `/api/v1`), que é público e responde só `UP` ou `DOWN`. Para testar pelo Swagger, faça o login, copie o `token`, clique em **Authorize** e cole.

| Método | Rota | Descrição |
|---|---|---|
| POST | `/auth/login` | Login (público) |
| POST | `/auth/forgot-password` | Envia por e-mail um código de 6 dígitos, válido por 15 minutos (público) |
| POST | `/auth/reset-password` | Troca a senha usando o código (público) |
| POST | `/auth/logout` | Revoga o token atual |
| GET | `/auth/me` | Usuário logado, com permissões e escopo |
| GET, POST, PUT, PATCH, DELETE | `/usuarios` | Gerencia usuários (o DELETE desativa) |
| GET, POST, PATCH | `/turmas` | Turmas, aprendizes da turma e ranking (`/turmas/{id}/ranking`) |
| GET, POST, PUT | `/aprendizes` | Aprendizes, conversas, interesses e histórico |
| POST | `/aprendizes/importar/turma/{turmaId}` | Importa aprendizes de uma planilha (só endereços `https`) |
| GET, POST, PUT, PATCH | `/oportunidades` | Oportunidades e mudança de status |
| GET | `/oportunidades/{id}/candidatos` | Ranking de candidatos da oportunidade (somente leitura) |
| GET, POST | `/indicacoes` | Indicações, elegíveis, indicação em lote e cancelamento |
| PATCH | `/indicacoes/{id}/status` | Altera o status da indicação |
| GET, POST, PUT | `/entrevistas` | Agenda, reagenda e registra o resultado (`/entrevistas/{id}/resultado`) |
| POST | `/indicacoes/{id}/alocacao` | Registra a alocação de um aprovado |
| GET | `/aprovados`, `/indicadores/oportunidades`, `/dashboard/resumo` | Aprovados e indicadores do processo |

Os erros seguem o formato `application/problem+json`, sem detalhes internos:

| Código | Quando acontece |
|---|---|
| `400` | Requisição inválida (campos obrigatórios, formato, validação) |
| `401` | Sem token, token inválido, vencido ou revogado, ou credenciais erradas |
| `403` | Sem permissão para a ação ou fora do escopo do usuário |
| `404` | Registro não encontrado |
| `409` | Conflito de dados (duplicidade ou edição simultânea) |
| `422` | Regra de negócio violada (por exemplo, transição de status inválida) |
| `429` | Muitas tentativas de login (5 em 15 minutos) |

Status usados no processo:

- **Oportunidade:** `ABERTA`, `FINALIZADA`, `CANCELADA`
- **Indicação:** `INDICADA`, `EM_ENTREVISTA`, `APROVADA`, `REPROVADA`, `RETIRADA`
- **Entrevista:** `AGENDADA`, `APROVADO`, `REPROVADO`
- **Alocação:** `ATIVA`, `ENCERRADA`, `CANCELADA`

## 8. Produção

Em produção, a API usa o PostgreSQL do **Neon** (schema `weg_selection`) com `ddl-auto=validate`: o Hibernate só confere se as tabelas batem com as entidades e não altera o banco. É preciso:

- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` e `JWT_SECRET`.
- As variáveis de e-mail (`MAIL_USERNAME`, `MAIL_PASSWORD`), `FRONTEND_URL` e `CORS_ORIGENS` com o endereço real do front.
- `SWAGGER_HABILITADO=false`.
- **Não** ativar o perfil `dev`.

Mudanças de banco ficam em [`docs/sql/`](docs/sql/) e são aplicadas manualmente no Neon (o projeto não usa Flyway). Antes de rodar qualquer script, crie um branch de backup no painel do Neon (*Branches > Create branch*).

### Containerização

O [`Dockerfile`](Dockerfile) gera a imagem de produção da API:

| O quê | Como |
|---|---|
| **Build multi-stage** | O 1º estágio compila com Maven + JDK 21. O 2º leva só o JRE 21, sem Maven nem código-fonte. |
| **Camadas do Spring Boot** | O JAR é separado em dependências, loader e código (`-Djarmode=tools extract --layers`). Mudar só o código não refaz a camada das dependências. |
| **Usuário sem privilégios** | O processo roda como o usuário `weg` (uid 1001), nunca como `root`. |
| **Memória da JVM** | `-XX:MaxRAMPercentage=75.0`: a JVM usa até 75% do limite de memória do container. Com `-XX:+ExitOnOutOfMemoryError`, ela encerra em vez de travar. Dá para trocar com a variável `JAVA_TOOL_OPTIONS`. |
| **Healthcheck** | O Docker consulta `/actuator/health` a cada 15 s. O container só fica `healthy` quando a API responde e o banco está conectado. |
| **Sem segredos na imagem** | Banco, `JWT_SECRET` e e-mail chegam por variável de ambiente. O [`.dockerignore`](.dockerignore) deixa de fora `.env`, `.git`, fotos, backups e documentos. |

Os dois arquivos de compose:

| Arquivo | Para quê |
|---|---|
| [`docker/docker-compose.dev.yml`](docker/docker-compose.dev.yml) | Sistema completo local: banco, API (build do código), front e Mailpit, sem senha real |
| [`docker/docker-compose.prod.yml`](docker/docker-compose.prod.yml) | Só a API, com a imagem do Docker Hub ligada ao Neon. Lê o `docker/.env`, desliga o Swagger, guarda as fotos num volume, reinicia sozinha se cair e limita a memória a 1 GB. |

Para gerar e publicar a imagem no Docker Hub ([`miguelsebastiana/weg-backend`](https://hub.docker.com/r/miguelsebastiana/weg-backend)):

```bash
docker build -t miguelsebastiana/weg-backend:latest .
docker push miguelsebastiana/weg-backend:latest
```

Para subir a API de produção (com o `docker/.env` preenchido):

```bash
docker compose -f docker/docker-compose.prod.yml up -d
docker compose -f docker/docker-compose.prod.yml ps      # a coluna STATUS mostra (healthy)
```

## 9. Problemas comuns

- **`error during connect` ou `docker_engine` ao rodar o Docker:** o Docker Desktop não está aberto. Abra e espere aparecer "Engine running" (o `iniciar.cmd` faz isso sozinho).
- **`'powershell' não é reconhecido` ao abrir o `iniciar.cmd`:** atualize o repositório (`git pull`). A versão atual chama o PowerShell pelo caminho completo e não depende do PATH do computador.
- **`port is already allocated`:** a porta já está em uso. Use o `iniciar.cmd` ou veja [Porta ocupada](#porta-ocupada).
- **O login falha logo depois de subir:** a API ainda está iniciando. Espere um pouco ou acompanhe com `docker compose -f docker/docker-compose.dev.yml logs -f backend`.
- **O login responde 429:** foram 5 tentativas erradas com o mesmo e-mail. Espere 15 minutos ou reinicie a API.
- **Logado, mas tudo responde 401:** o navegador guardou um token de outro ambiente (por exemplo, do Neon). Saia e faça login de novo.
- **A API não sobe pelo Maven e reclama de `JWT_SECRET` ou do banco:** as variáveis do `docker/.env` não foram carregadas. Veja o passo 3 de [Desenvolvimento](#4-desenvolvimento).
- **Registrar o resultado da entrevista pela API (Swagger ou curl) responde 409:** envie também `registradoPorId` com o id do usuário logado (está em `GET /auth/me`). O site já faz isso sozinho.
- **O e-mail não chega:** no Docker, ele aparece no Mailpit (http://localhost:8025). Fora do Docker, confira `MAIL_USERNAME` e `MAIL_PASSWORD`.

## 10. Equipe

| Integrante | Responsabilidade | GitHub |
|---|---|---|
| Miguel Ricardo Sebastiana | Tech lead e código em geral | [@MiguelSebastiana](https://github.com/MiguelSebastiana) |
| Matheus Felipe Alves Ribeiro | Código em geral e banco de dados | [@matheus-ribeiro08](https://github.com/matheus-ribeiro08) |
| Adriel Cavalheiro | Front-end, apoio no back-end e testes de integração | [@adriel0610](https://github.com/adriel0610) |
| Daniel Erthal Dapper | Front-end e apoio no back-end | [@DanielEDapper](https://github.com/DanielEDapper) |
| Mariana Costa da Silva | Front-end e apoio no back-end | [@Mariana-Costa80](https://github.com/Mariana-Costa80) |

Projeto Integrador · **CentroWEG** · Informática para Internet
