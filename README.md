<div align="center">

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:0a1628,100:1b5e9e&height=200&section=header&text=WEG%20Selection&fontSize=56&fontColor=ffffff&fontAlignY=38&desc=Sistema%20de%20gest%C3%A3o%20e%20sele%C3%A7%C3%A3o%20de%20aprendizes&descSize=20&descAlignY=60" alt="WEG Selection" width="100%" />

### Backend · API REST

![STATUS](https://img.shields.io/badge/STATUS-EM%20DESENVOLVIMENTO-6FA8DC?style=flat-square&labelColor=0d1117)
![PROJETO](https://img.shields.io/badge/PROJETO-INTEGRADOR-1E6BB8?style=flat-square&labelColor=0d1117)
![CENTROWEG](https://img.shields.io/badge/CENTROWEG-INFORM%C3%81TICA%20PARA%20INTERNET-6FA8DC?style=flat-square&labelColor=0d1117)
![WEG](https://img.shields.io/badge/WEG-SELECTION-1E6BB8?style=flat-square&labelColor=0d1117)

</div>

---

## 📌 Sumário

- [Sobre o projeto](#-sobre-o-projeto)
- [O problema](#-o-problema)
- [A proposta](#-a-proposta)
- [Como funciona](#-como-funciona)
- [Perfis](#-perfis)
- [Tecnologias](#-tecnologias)
- [Arquitetura](#-arquitetura)
- [Estrutura de pastas](#-estrutura-de-pastas)
- [Módulos do sistema](#-módulos-do-sistema)
- [Segurança e tratamento de erros](#-segurança-e-tratamento-de-erros)
- [Requisitos e especificações](#-requisitos-e-especificações)
- [Como executar](#-como-executar)
- [Documentação da API](#-documentação-da-api)
- [Testes](#-testes)
- [Fluxo de trabalho](#-fluxo-de-trabalho)
- [Equipe](#-equipe)

---

## 👋 Sobre o projeto

O **WEG Selection** é uma aplicação desenvolvida como **Projeto Integrador do CentroWEG**, criada para apoiar o processo de indicação e seleção de aprendizes para oportunidades dentro da empresa.

Este repositório contém o **backend**: uma API REST que centraliza informações antes distribuídas entre diferentes etapas do processo, permitindo acompanhar **oportunidades, aprendizes, indicações, entrevistas e resultados** em um único ambiente.

---

## 🎯 O problema

O processo de seleção de aprendizes envolve diferentes informações, pessoas e etapas.

A necessidade de consultar dados acadêmicos, acompanhar oportunidades, analisar o perfil dos aprendizes e registrar as decisões pode tornar o processo mais complexo e dificultar a rastreabilidade das informações.

---

## 💡 A proposta

A plataforma reúne em um único sistema:

- 👥 Informações dos aprendizes
- 🎓 Dados acadêmicos e desempenho técnico
- 💼 Oportunidades disponíveis
- 📊 Ranking técnico dos aprendizes
- 📝 Histórico de conversas e acompanhamentos
- 📋 Indicações
- 📅 Entrevistas
- ✅ Resultados e alocações
- 📈 Indicadores do processo

---

## 🔄 Como funciona

```mermaid
flowchart TD
    A([Oportunidade]) --> B[Cadastro no sistema]
    B --> C[Análise dos aprendizes elegíveis]
    C --> D[Ranking técnico]
    D --> E[Análise de compatibilidade com filtros]
    E --> F[Avaliação do coordenador]
    F --> G[Indicação]
    G --> H[Entrevista]
    H --> I[Resultado]
    I --> J([Alocação])

    classDef ponta fill:#1E6BB8,stroke:#0a1628,color:#ffffff;
    class A,J ponta;
```

O sistema **sugere** (ranking e compatibilidade) e o **coordenador decide**: nenhuma indicação é feita automaticamente.

---

## 👥 Perfis

### 🧑‍💼 Coordenador
Responsável pela análise dos aprendizes e das oportunidades.

- Consulta aprendizes e turmas
- Visualiza desempenho acadêmico
- Consulta histórico de conversas
- Analisa rankings
- Realiza indicações
- Acompanha o processo

### 📋 Autor do Processo
Responsável pela centralização e acompanhamento das oportunidades.

- Cadastra oportunidades
- Consulta indicações
- Agenda entrevistas
- Registra retornos
- Acompanha resultados
- Consulta indicadores

### 📊 Gestão CTW
Acompanha informações consolidadas do processo.

- Visualiza indicadores
- Consulta aprendizes aprovados
- Acompanha resultados da gestão

### 🔧 Administrador
Responsável pelo gerenciamento dos usuários e das permissões de acesso.

> A matriz completa de permissões por perfil está na spec [`000-login-perfis-e-permissoes`](specs/000-login-perfis-e-permissoes/).

---

## 💻 Tecnologias

<div align="center">

<img src="https://skillicons.dev/icons?i=java,spring,postgres,maven,docker,git,github,idea,vscode&perline=9" alt="Tecnologias" />

![REST API](https://img.shields.io/badge/REST%20API-0F3D6E?style=flat-square)
![JPA](https://img.shields.io/badge/JPA-1E6BB8?style=flat-square)
![JUNIT](https://img.shields.io/badge/JUNIT%205-6FA8DC?style=flat-square&logo=junit5&logoColor=white)
![SWAGGER](https://img.shields.io/badge/SWAGGER-0F3D6E?style=flat-square&logo=swagger&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-1E6BB8?style=flat-square&logo=jsonwebtokens&logoColor=white)

</div>

| Camada | Tecnologia |
|---|---|
| Linguagem | **Java 21** (com `record` para DTOs imutáveis) |
| Framework | **Spring Boot 4** |
| Persistência | Spring Data JPA / Hibernate |
| Banco de dados | **PostgreSQL** (Neon na nuvem; PostgreSQL 18 local no ambiente de desenvolvimento) |
| Segurança | Spring Security + **JWT** |
| Documentação | OpenAPI 3 / Swagger (`specs/openapi.yaml`) |
| Contêineres | Docker e Docker Compose (*multi-stage build*), imagens no Docker Hub |
| Build | Apache Maven |
| Testes | JUnit 5 |

O front-end ([WEGSelection-Frontend](https://github.com/WEG-Selection/WEGSelection-Frontend), Next.js + React + TypeScript) consome esta API.

---

## 🧱 Arquitetura

O backend adota **Package-by-Feature** (organização por domínio), alinhado a princípios de **Clean Architecture** e a um **DDD prático**. Cada módulo encapsula as próprias camadas, o que dá alta coesão e baixo acoplamento entre os domínios.

```mermaid
flowchart LR
    FE["Front-end<br/>Next.js + TypeScript"] -->|HTTP / JSON| API["REST API<br/>Controller + DTO"]
    API --> SVC["Service<br/>regras de negócio"]
    SVC --> REPO["Repository<br/>Spring Data JPA"]
    REPO --> DB[("PostgreSQL")]
```

### Estrutura interna de cada módulo

```text
[ dominio ]
├── controller/   # Endpoints REST: recebe a requisição e devolve a resposta HTTP
├── dto/          # Data Transfer Objects imutáveis, definidos como Java records
├── mapper/       # Mappers (@Component) para converter Entity <-> DTO
├── model/        # Entidades JPA, mapeamentos relacionais e validações
├── repository/   # Interfaces Spring Data JPA de acesso ao banco
└── service/      # Regras de negócio e controle transacional (@Transactional)
```

### Responsabilidade de cada camada

| Camada | Faz | Não faz |
|---|---|---|
| **Controller** | Recebe o pedido, valida o contrato (`@Valid`) e devolve **DTO** | Decidir regra de negócio |
| **Service** | Concentra **todas** as regras do sistema | Escrever SQL |
| **Repository** | Lê e grava no banco | Aplicar regra de negócio |
| **Entity** | Representa uma tabela do banco | Conter regra de fluxo |

### 🔐 Regras que não se quebram

1. **Cada tabela tem um Service dono.** Só ele grava nela; os outros módulos pedem a ele.
2. **Toda mudança de status é registrada** no histórico (`compartilhado/historico`).
3. **A permissão é conferida dentro do Service**, e não só no Controller.
4. **O Controller nunca devolve Entity**, apenas DTO. Assim, a senha do usuário nunca sai do servidor.
5. **Ações do sistema não têm endpoint**: só outro código as chama.

---

## 📂 Estrutura de pastas

```text
WEG-Selection/
├── .mvn/                     # Wrapper do Maven
├── database/backup/          # Backup do banco usado no ambiente de desenvolvimento
├── docker/                   # Orquestração do ambiente
│   ├── docker-compose.dev.yml   # Ambiente de desenvolvimento (tudo local, sem senha)
│   ├── .env.dev                 # Configuração do ambiente de desenvolvimento
│   ├── dev/                     # Script de dados fictícios do ambiente de desenvolvimento
│   ├── initdb/                  # Scripts que preparam o banco local
│   └── pacote/                  # Arquivos do pacote .zip da apresentação
├── docs/                     # Decisões, DER e diagramas de processo
│   ├── der-v3-matching.pdf
│   ├── fluxograma-processo.drawio
│   ├── decisoes.md
│   └── guia.md
├── specs/                    # Especificações por funcionalidade (SDD) e contrato da API
│   ├── 000-login-perfis-e-permissoes/
│   ├── 001-aprendizes-e-turmas/
│   ├── 002-conversas-e-interesses/
│   ├── 003-oportunidades-e-requisitos/
│   ├── 004-matching/
│   ├── 005-indicacoes-entrevistas-alocacao/
│   ├── 006-indicadores/
│   ├── 007-historico-e-carga-de-dados/
│   └── openapi.yaml
└── src/
    └── main/
        ├── java/com/example/WEG_Selection/
        │   ├── acesso/        # Papéis e matriz de permissões
        │   ├── admin/         # Dashboard do administrador (usuários com problema e pendências)
        │   ├── alocacao/      # Alocação final de aprendizes aprovados
        │   ├── aprendiz/      # Aprendizes, notas e áreas de interesse
        │   ├── auth/          # Autenticação, emissão e validação de JWT
        │   ├── compartilhado/ # Recursos reutilizáveis e configurações globais
        │   │   ├── config/    # CORS e OpenAPI
        │   │   ├── exception/ # GlobalExceptionHandler e exceções customizadas
        │   │   ├── historico/ # Histórico de auditoria e ações do sistema
        │   │   └── security/  # JwtAuthenticationFilter e SecurityConfig
        │   ├── conversa/      # Acompanhamento e competências (competencia_tag)
        │   ├── curso/         # Cadastro de cursos
        │   ├── disciplina/    # Disciplinas vinculadas a cursos
        │   ├── entrevista/    # Agendamento, pareceres e resultados
        │   ├── indicacao/     # Indicação de aprendizes e compatibilidade
        │   ├── indicador/     # Painéis e indicadores do processo (dashboard)
        │   ├── interesse/     # Áreas de interesse
        │   ├── notificacao/   # Notificações do sistema
        │   ├── oportunidade/  # Vagas e requisitos por disciplina
        │   ├── turma/         # Turmas e período letivo
        │   └── usuario/       # Usuários do sistema
        └── resources/
            ├── application.yml
            └── db/            # Scripts de migração e cargas iniciais
```

---

## 🧩 Módulos do sistema

| Módulo | Responsabilidade principal |
|---|---|
| `auth` e `compartilhado.security` | Autenticação via JWT, controle de sessão e autorização por papel |
| `aprendiz` e `interesse` | Cadastro do aprendiz, histórico acadêmico, boletins e vínculo N:M com áreas de interesse |
| `turma` e `curso` | Estruturas letivas e contagem regressiva para a formatura |
| `oportunidade` | Registro de vagas, perfil desejado, prazos e requisitos por disciplina (`requisito_disciplina`) |
| `indicacao` e `entrevista` | Fluxo de indicação, agendamento de entrevistas e resultados (Aprovado / Não aprovado) |
| `alocacao` | Encaminhamento e consolidação da contratação do aprendiz selecionado |
| `conversa` | Acompanhamento individual e registros de feedback com marcadores de competência (`CompetenciaTag`) |
| `indicador` | Painéis e indicadores do processo seletivo |
| `admin` | Dashboard do administrador: usuários com problema, falhas de login e de e-mail, pendências |

---

## 🔒 Segurança e tratamento de erros

- **Autenticação:** JWT enviado no cabeçalho `Authorization: Bearer <token>`.
- **Autorização:** por papel e permissão, conferida na camada de serviço.
- **Senhas:** armazenadas apenas como *hash*, nunca em texto.
- **Dados pessoais (LGPD):** CPF mascarado nas respostas, e dados acadêmicos e conversas de aprendizes ficam restritos ao Coordenador.

Os erros passam por um manipulador global (`GlobalExceptionHandler`), com validações via Jakarta Validation:

| Código | Quando acontece | Tratamento |
|---|---|---|
| `400 Bad Request` | Falha no contrato da requisição (`@Valid`, `@NotBlank`, `@Email`, `@Size`) | `GlobalExceptionHandler` |
| `401 Unauthorized` | Acesso sem token válido | `AutenticacaoEntryPoint` |
| `403 Forbidden` | Usuário sem privilégio suficiente | `AcessoNegadoHandler` |
| `404 Not Found` | Entidade solicitada por ID não existe | `RecursoNaoEncontradoException` |
| `409 Conflict` | Duplicidade de dados ou violação de integridade | `RegraDeNegocioException` |

---

## 📋 Requisitos e especificações

O projeto segue **SDD (Spec-Driven Development)**: cada funcionalidade tem uma spec com requisitos e critérios de aceite, e cada critério vira teste. O contrato da API fica em [`specs/openapi.yaml`](specs/openapi.yaml).

| Spec | Requisitos funcionais |
|---|---|
| `000-login-perfis-e-permissoes` | RF01 Autenticação de usuários · RF02 Gerenciamento de usuários |
| `001-aprendizes-e-turmas` | RF03 Cadastro de aprendizes · RF04 Consulta de aprendizes · RF07 Atualização de informações acadêmicas · RF19 Aprendizes próximos da conclusão |
| `002-conversas-e-interesses` | RF05 Registro do histórico de conversas · RF06 Consulta do histórico de conversas |
| `003-oportunidades-e-requisitos` | RF08 Cadastro · RF09 Validação · RF10 Consulta e filtragem · RF11 Atualização da situação |
| `004-matching` | RF12 Aprendizes por oportunidade · RF13 Classificação técnica |
| `005-indicacoes-entrevistas-alocacao` | RF14 Indicação · RF15 Acompanhamento · RF16 Resultados das entrevistas · RF17 Situação da alocação |
| `006-indicadores` | RF18 Painel por turma · RF20 Indicadores de oportunidades |
| `007-historico-e-carga-de-dados` | RF21 Histórico de alterações |

---

## 🐳 Como executar

Existem duas formas de rodar o sistema completo (front + back):

| Forma | Para quem | Banco |
|---|---|---|
| [**Ambiente de desenvolvimento**](#-rodar-localmente-ambiente-de-desenvolvimento) | Qualquer pessoa que clonar o repositório | Local, com dados fictícios, **sem senha nenhuma** |
| [**Pacote `.zip` da apresentação**](#abrindo-com-o-arquivo-zip) | Equipe | Banco real do projeto (Neon) |

### 💻 Rodar localmente (ambiente de desenvolvimento)

Tudo roda no seu computador: banco PostgreSQL, API, front-end e uma caixa de e-mail de teste. Não precisa pedir nenhuma senha: a configuração deste ambiente fica em [`docker/.env.dev`](docker/.env.dev), com valores que só valem para o banco local e descartável.

**Pré-requisitos:** [Git](https://git-scm.com/) e [Docker Desktop](https://www.docker.com/products/docker-desktop/) aberto.

```bash
git clone https://github.com/WEG-Selection/WEGSelection-BackEnd.git
cd WEGSelection-BackEnd
docker compose -f docker/docker-compose.dev.yml up -d --build
```

Na primeira vez leva alguns minutos (compila a API e restaura o banco). Depois, acesse:

| Endereço | O quê |
|---|---|
| http://localhost:3000 | Sistema (front-end) |
| http://localhost:8080/swagger-ui.html | API (Swagger) |
| http://localhost:8025 | E-mails enviados pelo sistema (Mailpit) |

**Usuários de demonstração** (senha de todos: **`Dev@2026`**):

| Perfil | E-mail |
|---|---|
| Administrador | `admin.dev@weg.net` |
| Coordenador | `coordenador1@weg.dev` (também `coordenador2` e `coordenador3`) |
| Autor do Processo | `autor@weg.dev` |
| Gestão CTW | `gestao@weg.dev` |

O banco é criado a partir de [`database/backup/weg_selection.backup`](database/backup/) e o script [`docker/dev/05-dados-desenvolvimento.sql`](docker/dev/05-dados-desenvolvimento.sql) troca os usuários por fictícios. Os e-mails do sistema (recuperação de senha, entrevista, aprovação…) **não saem do computador**: aparecem no Mailpit.

<details>
<summary><b>Comandos úteis</b></summary>

```bash
# Parar (mantém os dados)
docker compose -f docker/docker-compose.dev.yml down

# Parar e apagar o banco (na próxima subida ele é criado de novo, do zero)
docker compose -f docker/docker-compose.dev.yml down -v

# Ver os logs da API
docker compose -f docker/docker-compose.dev.yml logs -f backend
```

Portas 3000/8080 ocupadas? Escolha outras antes de subir, por exemplo `PORTA_FRONT=3100 PORTA_API=8180` (no PowerShell: `$env:PORTA_FRONT=3100; $env:PORTA_API=8180`).

</details>

### 🔐 Pacote `.zip` da apresentação (banco real)

O pacote roda o sistema ligado ao banco real do projeto e **não fica no repositório**, porque leva as senhas. As imagens são baixadas do **Docker Hub**:

| Imagem | Conteúdo |
|---|---|
| [`miguelsebastiana/weg-backend`](https://hub.docker.com/r/miguelsebastiana/weg-backend) | API Spring Boot (esta `develop`) |
| [`miguelsebastiana/weg-frontend`](https://hub.docker.com/r/miguelsebastiana/weg-frontend) | Front-end Next.js |

Pré-requisitos: Windows com o [Docker Desktop](https://www.docker.com/products/docker-desktop/) e internet na primeira vez.

#### Abrindo com o arquivo `.zip`

1. **Pegue o `WEGSelection-Apresentacao.zip`** com o techlead. Ele **não fica no repositório**, porque leva o `.env` com as senhas do banco.
2. **Extraia o `.zip`**: botão direito › **Extrair tudo...**. Não rode os arquivos de dentro do `.zip`.
3. Na pasta extraída, dê **dois cliques em `INICIAR.cmd`**. Ele:
   - liga o Docker Desktop, se estiver fechado;
   - baixa a versão mais nova do back e do front do Docker Hub;
   - sobe o sistema ligado ao banco (Neon) e abre o navegador.
4. Para desligar, dê **dois cliques em `PARAR.cmd`**.

| Endereço | O quê |
|---|---|
| http://localhost:3000 | Sistema (front-end) |
| http://localhost:8080/swagger-ui.html | API (Swagger) |

> **Sem internet?** Use o `INICIAR-SEM-INTERNET.cmd`. Ele usa um banco local, restaurado de um backup que vai dentro do pacote (precisa ter rodado ao menos uma vez com internet no computador).

#### Atualizando o sistema

Para o `.zip` passar a usar código novo, basta **publicar a imagem** no Docker Hub; o `INICIAR` baixa a versão nova sozinho, sem precisar gerar outro arquivo.

```bash
# Back-end (na raiz deste repositório)
docker build -t miguelsebastiana/weg-backend:latest .
docker push miguelsebastiana/weg-backend:latest

# Front-end (na pasta weg-selection-frontend do repositório do front)
docker build -t miguelsebastiana/weg-frontend:latest .
docker push miguelsebastiana/weg-frontend:latest
```

Gere um `.zip` novo (`gerar-pacote-apresentacao.cmd`, na raiz deste repositório) só quando mudar o que vai dentro dele: o `docker/.env`, os arquivos de `docker/pacote/`, o backup do banco local ou as fotos de perfil.

<details>
<summary><b>Para desenvolver: sem Docker</b></summary>

Requer **JDK 21** e um **PostgreSQL** em execução. Configure `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` e `JWT_SECRET` como variáveis de ambiente e rode:

```bash
./mvnw spring-boot:run
```

</details>

---

## 📖 Documentação da API

| Recurso | Endereço |
|---|---|
| Swagger UI (interface interativa) | http://localhost:8080/swagger-ui.html |
| Especificação OpenAPI | [`specs/openapi.yaml`](specs/openapi.yaml) |
| Caminho base da API | `/api/v1` |

**Exemplo de autenticação**

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"identificador": "usuario@exemplo.com", "senha": "sua-senha"}'
```

Use o token recebido nas demais chamadas:

```bash
curl http://localhost:8080/api/v1/turmas -H "Authorization: Bearer <token>"
```

---

## 🧪 Testes

```bash
./mvnw test
```

Cada critério de aceite das specs vira pelo menos um teste (JUnit 5).

---

## 🤝 Fluxo de trabalho

- Cada **requisito funcional (RF)** é uma *issue* do projeto.
- Uma **branch por RF**: `rf08-cadastro-oportunidades`.
- **Pull Request** com revisão de outra pessoa e `Closes #8` na descrição, para a issue fechar sozinha.
- O contrato da API (`specs/openapi.yaml`) é combinado entre back-end e front-end **antes** de implementar.
- Só dados **fictícios** no repositório: nada de dados reais de aprendizes.

---

## 👨‍💻 Equipe

| Integrante | Responsabilidade | GitHub |
|---|---|---|
| _Matheus Felipe Alves Ribeiro_ | _Código em geral e banco de dados_ | [@matheus](https://github.com/matheus-ribeiro08) |
| _Miguel Ricardo Sebastiana_ | _Código em geral e techlead_ | [@miguel](https://github.com/MiguelSebastiana) |
| _Adriel Cavalheiro_ | _Focar no front-end e ajudar no back-end e fazer a parte de integração de testes_ | [@adriel](https://github.com/adriel0610) |
| _Daniel Erthal Dapper_ | _Focar no front-end e ajudar no back-end_ | [@daniel](https://github.com/DanielEDapper) |
| _Mariana Costa da Silva_ | _Focar no front-end e ajudar no back-end_ | [@marina](https://github.com/Mariana-Costa80) |

---

<div align="center">

Projeto Integrador · **CentroWEG** · Informática para Internet

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:0a1628,100:1b5e9e&height=100&section=footer" alt="" width="100%" />

</div>
