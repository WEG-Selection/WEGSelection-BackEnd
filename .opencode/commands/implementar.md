---
description: Implementa uma tarefa seguindo as specs (SDD)
---
Tarefa: $ARGUMENTS

Siga o fluxo SDD deste repositório:
1. Identifique a spec da funcionalidade em `specs/` e leia a `spec.md` correspondente.
2. Liste os critérios de aceite (IDs) que esta tarefa atende.
3. Se algo estiver marcado [CONFIRMAR] ou ambíguo, pergunte antes de codar.
4. Implemente somente o escopo da tarefa, com testes nomeados pelo ID do critério.
5. Documente todo código novo com Javadoc e, nos controllers e DTOs, com anotações OpenAPI (regras na seção "Documentação obrigatória" do AGENTS.md), conferindo contra `specs/openapi.yaml`.
6. Rode `mvn test` e informe o resultado.
7. Termine listando arquivos alterados, critérios atendidos, confirmação da documentação e pendências. Não faça commit.
