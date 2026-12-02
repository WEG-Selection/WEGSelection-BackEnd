# Homologação da release candidata — Avaliação 05 (Spring Boot)

Auditoria e testes automatizados do back-end WEG Selection sobre a release candidata
`develop @ 8163bee`, feitos na branch `test/homologacao-qa` em 18/11/2026.

## Entregas

| Entrega | Onde está |
| --- | --- |
| 1. Projeto com a suíte de testes configurada | `src/test/java` (espelha `src/main/java`), `src/test/resources/application-test.yml`, `pom.xml` (starters de teste, JaCoCo, Surefire, perfil `nao-conformidades`) e `.github/workflows/ci.yml` |
| 2. Planilha de Execução do Plano de Testes de API | Planilha no Claude (download em .xlsx pela própria página) e cópia em CSV nesta pasta: `1-resumo-por-modulo.csv`, `2-execucao-api.csv`, `3-regressao-existente.csv` |
| 3. Relatório de Não Conformidades e Análise Técnica | Documento no Claude (exporta para .docx ou PDF) |

## Como reproduzir

```bash
# Gate de regressão: compila, roda os testes, gera o JaCoCo e exige 50% de linhas
./mvnw -B verify

# Reproduz as não conformidades abertas (falha de propósito enquanto elas existirem)
./mvnw -B test -Pnao-conformidades
```

Nenhuma variável de ambiente é necessária: o perfil `test` usa H2 em memória e valores fictícios.
Relatórios: `target/surefire-reports` (um XML por classe, com o ID `CT-…` de cada caso) e
`target/site/jacoco/index.html`.

## Resultado da execução (18/11/2026)

| Execução | Testes | Resultado |
| --- | --- | --- |
| `./mvnw -B verify` (gate) | 381 | 381 aprovados, 0 avisos; cobertura de linhas 64,4% e de ramos 38,9% (antes: 44,1% e 26,7%) |
| `./mvnw -B test -Pnao-conformidades` | 66 | 63 reprovam de propósito (reproduzem NC-02 a NC-14 e NC-17), 3 controles aprovados |

Medição sobre `develop @ a8cb397`, que inclui esta homologação (PR #315) e os testes de
services, foto, concorrência e cabeçalho `Location` acrescentados no PR #316.

## Arquivos desta pasta

| Arquivo | Conteúdo |
| --- | --- |
| `evidencias/mvn-verify.log` | Log completo do gate |
| `evidencias/mvn-nao-conformidades.log` | Log completo do perfil de não conformidades, com a falha de cada caso |
| `evidencias/concorrencia-*-output.txt` | Log das transações dos testes de `@Transactional` e concorrência (indicação, entrevista e usuário) |
| `evidencias/jacoco-antes.csv`, `evidencias/jacoco-depois.csv` | Cobertura por classe antes e depois da nova suíte |
| `gerar_planilha.py` | Gera os CSVs da planilha a partir dos XML do Surefire (`python gerar_planilha.py <evidencias> <saida>`) |

## Convenções da suíte

- Nome do método descreve o comportamento (`deveRetornar400QuandoTituloForNuloOuVazio`) e o
  `@DisplayName` carrega o ID do caso e o requisito (`CT-OPO-05 · … → 400`). Corpo em Dado / Quando / Então.
- `ApiWebMvcTestBase` + `SegurancaApiTestConfig`: base dos testes `@WebMvcTest`, com a cadeia de
  segurança real e asserção única do formato `application/problem+json`.
- `MassaDeDadosFicticia`: entidades fictícias (domínio `.test`, RFC 2606) para `@DataJpaTest` e integração.
- `@NaoConformidade("NC-xx")`: marca o teste que reproduz um defeito aberto. Ao corrigir o defeito,
  remova a anotação e o teste passa a valer no gate.
