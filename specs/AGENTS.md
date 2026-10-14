# Instruções para o agente de IA — WEG Selection (Backend)

Este projeto segue **SDD (Spec-Driven Development)**. A spec manda; o código obedece.

## Antes de qualquer tarefa
1. Leia `specs/constitution.md` (5 regras inquebráveis).
2. Leia a `spec.md` da funcionalidade citada (pasta `specs/NNN-.../`).
3. Consulte **só as rotas necessárias** em `specs/openapi.yaml` (o arquivo é grande: use busca, não leia inteiro).
4. Veja o que já existe no repositório antes de criar classes novas.

## Regras de trabalho
- Implemente **apenas** o que a spec e a tarefa pedem. Nada de funcionalidades extras.
- Itens marcados **[CONFIRMAR]** na spec **não são decisão**: pergunte antes de assumir.
- Se spec e código divergirem, **pare e avise**; não mude a spec por conta própria.
- Testes levam o ID do critério no nome, ex.: `rf01_a2_credenciais_invalidas_retorna_401`.
- Pacote por funcionalidade (ex.: `acesso`, `aprendiz`, `oportunidade`, `indicacao`).
- Segredos e chaves **somente** por variável de ambiente. Nunca no código, log ou commit.
- Erros no formato `problem+json`, sem vazar detalhe interno.
- Acesso sempre por **permissão** (não por perfil) e respeitando o **escopo** do usuário.
- CPF e dados pessoais nunca em log, prompt de IA ou resposta sem máscara.

## Documentação obrigatória (Javadoc + OpenAPI)
Todo código novo ou alterado deve sair **documentado**. Não entregue a tarefa sem isso.

**Javadoc (em português)**
- Toda classe, interface, enum e record: o que é e qual a responsabilidade (1 a 3 linhas).
- Todo método `public` ou `protected`: o que faz e, quando importar, o porquê; use `@param`, `@return` e `@throws`.
- Cite o critério da spec que o código atende, ex.: `Atende RF01-A2 (specs/000-login-perfis-e-permissoes).`
- Não comente o óbvio: getters, setters e construtores triviais dispensam Javadoc.

**OpenAPI (anotações do springdoc)**
- Controller: `@Tag`, e em cada endpoint `@Operation(summary, description)`, citando a **permissão exigida** (o `x-permission` do `specs/openapi.yaml`).
- Respostas: `@ApiResponse` para cada status possível (200/201, 400, 401, 403, 404, 409, 422 conforme o contrato), usando o schema de erro `problem+json`.
- Parâmetros de path e query: `@Parameter(description = ...)`.
- DTOs de entrada e saída: `@Schema(description, example)` em cada campo. Exemplos **somente fictícios** (nunca CPF ou dado real).
- Endpoints autenticados: `@SecurityRequirement(name = "bearerAuth")`. O login é o único público.
- Se ainda não existir, crie uma única classe de configuração do OpenAPI (título, versão e o esquema `bearerAuth`) em `compartilhado/config`.
- Dependência: se o `../pom.xml` não tiver o springdoc, confira a versão do Spring Boot e adicione o `springdoc-openapi-starter-webmvc-ui` compatível. Se houver dúvida sobre a versão, pergunte.

**Consistência com o contrato**
- As anotações devem espelhar `specs/openapi.yaml` (rota, método, status, permissão). Se o código divergir do contrato, **pare e avise**; não altere o contrato por conta própria.

## Comandos
- Testes: `mvn test`
- Rodar: `mvn spring-boot:run`
- Rode `mvn test` ao final de cada tarefa e informe o resultado.

## Ao terminar uma tarefa
Liste: arquivos criados/alterados, critérios da spec atendidos (IDs), confirmação de que Javadoc e OpenAPI foram adicionados, e o que ficou pendente ou ambíguo.
Não faça commit; o commit é do desenvolvedor.
