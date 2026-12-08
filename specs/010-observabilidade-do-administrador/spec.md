# SPEC 010 — Observabilidade do administrador

**RFs:** RF24 · **Telas:** Dashboard do administrador · **Depende de:** 000

## 1. Objetivo
O dashboard do administrador passa a mostrar a saúde do sistema, e não os números do negócio (sugestão do professor, dez/2026): logins, falhas de e-mail, usuários com problema, pendências do processo e desempenho da API.

## 2. Regras
- Só leitura, com `USUARIO_GERENCIAR` (só o administrador).
- Contadores em memória, sem tabela nova (como as falhas de login e de e-mail): contam desde que a API subiu (`monitoradoDesde`) e zeram ao reiniciar.
- Guarda só método, rota (ids trocados por `{id}`), status e tempo. Nenhum dado pessoal, query string ou corpo (constituição, regra 4).

## 3. Critérios de aceite
- **RF24-A1** Toda requisição em `/api/**` é medida, inclusive as recusadas pela segurança (401/403): por rota, conta requisições, erros 4xx e 5xx, tempo médio e máximo; no geral, também o percentil 95 das últimas 2.000 requisições.
- **RF24-A2** `GET /admin/dashboard/desempenho` devolve os totais, os logins (aceitos, recusados e bloqueados com 429), a linha do tempo dos últimos 60 minutos (requisições, erros 5xx e tempo médio por minuto, minutos vazios zerados), as 5 rotas mais lentas e as 5 com mais erros.
- **RF24-A3** Traz a situação do banco (conexão válida e latência) e a memória da JVM (usada, máxima e threads).
- **RF24-A4** Sem `USUARIO_GERENCIAR` → `403`.
- **RF24-A5** O front monta o dashboard com `/admin/dashboard/resumo`, `/usuarios-com-problema`, `/falhas-login`, `/falhas-email`, `/pendencias` e `/desempenho`.

## 4. Fora de escopo
- Histórico de longo prazo (Prometheus/Grafana): fica como evolução.
