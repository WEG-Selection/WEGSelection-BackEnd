# WEG Selection Back-end: notas locais

Arquivo pessoal do Daniel. **Não fazer commit deste arquivo.**
Última atualização: 18/11/2026.

## Visão Geral

**Sistema:** WEG Selection organiza a seleção e a alocação de aprendizes do CentroWEG.

**Stack:** Java 21, Spring Boot 4.1.1, Spring Security com JWT, Spring Data JPA, PostgreSQL (Neon), H2 nos testes, Maven Wrapper, JaCoCo e GitHub Actions.

**Repositório:** `WEG-Selection/WEGSelection-BackEnd`, com `develop` como branch mais atualizada.

**Tarefa atual:** Avaliação 05 de Spring Boot, com entrega individual sobre o projeto do grupo.

| Entrega | Situação | Local |
| --- | --- | --- |
| Suíte de testes | Base do Miguel na `develop`, mais 13 classes novas ainda não executadas | `src/test/java` |
| Plano de Testes | Pronto | https://claude.ai/artifact/74XNRyWAQwo9UtkTbR3gMU |
| Anexo A: planilha de execução | Pronto, com 20 casos aguardando execução | https://claude.ai/artifact/Y1tAyMQWQpE1S1v3pWK9CW |
| Anexo B: relatório de não conformidades | Pronto, sujeito à atualização após a execução | https://claude.ai/artifact/J339SN5sUF68yfEtai8UoJ |

**Resultado registrado em 18/11/2026 (execução do Miguel):**

- 384 testes executados: 324 aprovados e 60 reprovados por defeitos reproduzidos
- Cobertura: 53,3% de linhas e 29,6% de ramos
- Parecer: não liberar a versão para produção

**Arquivos adicionados nesta pasta pelo Claude:**

- `rodar-testes-daniel.cmd`
- `claude.local.md`
- `src/test/java/com/example/WEG_Selection/CabecalhoLocationContratoTest.java`
- `src/test/java/com/example/WEG_Selection/curso/service/CursoServiceTest.java`
- `src/test/java/com/example/WEG_Selection/disciplina/service/DisciplinaServiceTest.java`
- `src/test/java/com/example/WEG_Selection/entrevista/service/EntrevistaConcorrenciaIntegrationTest.java`
- `src/test/java/com/example/WEG_Selection/interesse/service/InteresseServiceTest.java`
- `src/test/java/com/example/WEG_Selection/notificacao/service/EmailServiceTest.java`
- `src/test/java/com/example/WEG_Selection/oportunidade/service/OportunidadeServiceTest.java`
- `src/test/java/com/example/WEG_Selection/turma/controller/TurmaContratoControllerTest.java`
- `src/test/java/com/example/WEG_Selection/unidade/controller/UnidadeControllerTest.java`
- `src/test/java/com/example/WEG_Selection/usuario/controller/UsuarioFotoControllerTest.java`
- `src/test/java/com/example/WEG_Selection/usuario/service/FotoUsuarioServiceTest.java`
- `src/test/java/com/example/WEG_Selection/usuario/service/UsuarioConcorrenciaIntegrationTest.java`
- `src/test/java/com/example/WEG_Selection/usuario/service/UsuarioServiceRegrasTest.java`

Nenhum arquivo existente foi alterado.

## Formas de Trabalho

**Ambiente**

- Windows com PowerShell e IntelliJ
- JDK 21 e Maven Wrapper (`.\mvnw.cmd`)

**Comandos**

```powershell
# Suíte principal, com cobertura
.\mvnw.cmd -B -ntp clean verify

# Testes que reproduzem defeitos abertos (falham de propósito)
.\mvnw.cmd -B -ntp test -Pnao-conformidades
```

**Regras do projeto (`AGENTS.md`)**

- A spec manda: em caso de divergência entre spec e código, parar e avisar.
- Itens marcados com **[CONFIRMAR]** precisam de validação antes de serem assumidos.
- O commit é feito pelo desenvolvedor.
- Segredos ficam somente em variáveis de ambiente.
- Erros seguem o formato `application/problem+json`, sem detalhe interno.
- O acesso é verificado por permissão e respeita o escopo do usuário.
- CPF e dados pessoais não entram em logs nem em respostas sem máscara.
- Código novo inclui Javadoc e anotações OpenAPI.

**Convenções de teste**

- Usar o perfil `test`, com H2 e dados fictícios no domínio `.test`.
- Nomear os métodos pelo comportamento e colocar o ID do caso no `@DisplayName`.
- Organizar o corpo em Dado, Quando e Então.
- Espelhar os pacotes de `src/main/java` em `src/test/java`.
- Usar `@NaoConformidade("NC-xx")` em testes que reproduzem defeitos abertos.
- Remover essa anotação quando o defeito for corrigido.

**Preferências do Daniel**

- Entregar arquivos completos, não trechos.
- Pull requests com os tópicos: `## 📌 Descrição`, `## 🔄 O que foi alterado?`, `## 🧪 Como testar?` e `## ✅ Checklist`.

## Erros

### Não conformidades da API

| ID | Severidade | Problema | Causa principal |
| --- | --- | --- | --- |
| NC-03 | Crítica | Rotas sensíveis sem verificação de permissão | Controllers sem `@PreAuthorize` |
| NC-02 | Crítica | Credenciais e e-mails pessoais no repositório | Valores fixos em `application.yml` e `docker-compose.yml` |
| NC-04 | Alta | Indicação duplicada em requisições simultâneas | Verifica e depois grava, sem restrição única |
| NC-05 | Alta | Alocação duplicada em requisições simultâneas | Sem restrição única e sem `@Version` |
| NC-17 | Alta | Exclusão física, inclusive do último administrador | `UsuarioService.delete` ignora RF02-A3 e RF02-A7 |
| NC-07 | Alta | Payloads inválidos aceitos | Falta de `@Valid` e de restrições nos DTOs |
| NC-08 | Alta | Exceções sem tratamento global | Handlers ausentes em `GlobalHandlerException` |
| NC-10 | Alta | Detalhe de conversa retorna 404 | Caminho repetido no mapeamento da rota |
| NC-14 | Alta | CORS aberto e sem PATCH | Origem `*` e método ausente em `SecurityConfig` |
| NC-19 | Alta | Login sem limite de tentativas | Proteção contra força bruta não implementada |
| NC-06 | Média | Status incorretos em indicações | Exceções inadequadas e oportunidade não validada |
| NC-11 | Média | Logout inexistente | Rota não implementada |
| NC-18 | Média | Envio de e-mail sem teste isolado | Único teste depende de SMTP real |
| NC-09 | Média | Rotas fora do contrato e sem `Location` | Prefixo `/api/v1` não padronizado |
| NC-12 | Média | Valores de turno divergentes da spec | Código alterado sem atualizar spec e contrato |
| NC-13 | Média | Migrações ausentes | Flyway citado, mas não instalado |
| NC-20 | Baixa | Swagger público em qualquer ambiente | `permitAll` sem depender do perfil |

### Cuidados aprendidos

- **Não renomear `EmailServiceTeste`:** a classe pode enviar e-mails reais quando as credenciais estão configuradas.
- `GestaoController`, `HistoricoController` e `NotificacaoController` não têm endpoints.
- O ambiente em nuvem do Claude não acessa o Maven Central, então os testes precisam rodar nesta máquina.
- Os resultados atuais vieram da execução do Miguel e não devem ser apresentados como execução do Daniel.

## Pendências

### Urgente

- [ ] Trocar a senha do banco Neon.
- [ ] Remover as credenciais de `application.yml` e `docker/docker-compose.yml`.
- [ ] Limpar o histórico do Git.

### Avaliação

- [ ] Executar `rodar-testes-daniel.cmd`.
- [ ] Corrigir erros de compilação ou falhas inesperadas dos 13 testes novos.
- [ ] Atualizar os 20 casos pendentes no Anexo A com os resultados reais.
- [ ] Atualizar os números do Anexo B após a execução.
- [ ] Revisar o Plano de Testes, o Anexo A e o Anexo B antes da entrega.
- [ ] Confirmar com o professor como a base comum do grupo deve ser apresentada.

### Correções da API

- [ ] Prioridade P1: NC-02, NC-03, NC-04, NC-05, NC-07, NC-08 e NC-17.
- [ ] Prioridade P2: NC-06, NC-10, NC-11, NC-14, NC-18 e NC-19.
- [ ] Prioridade P3: NC-09, NC-12, NC-13 e NC-20.

### Limpeza antes do commit

- [ ] Não incluir `claude.local.md`, `rodar-testes-daniel.cmd` nem `evidencias-daniel/` no commit.
