# Teste de carga — RNF01

> 95% das consultas de classificação em até 2 segundos, sob carga de 300 usuários simultâneos.

Com a aplicação no ar (`docker compose up --build`), em outro terminal:

```powershell
docker compose --profile load-test run --rm k6
```

O k6 sobe de 0 a 300 usuários virtuais em 20 s, mantém 300 por 1 minuto e mostra o
resumo. Os critérios ficam em `thresholds` no script; se o p95 passar de 2 s ou mais
de 1% das requisições falhar, o comando termina com erro.

O que olhar no resumo:

- `http_req_duration{endpoint:classify}` → `p(95)` precisa ser menor que 2 s
- `http_req_failed` → perto de 0%
- `http_reqs` → requisições por segundo que o sistema aguentou

A latência medida dentro do ml-service também aparece em
http://localhost:8080/api/ml/metrics/latency (p50/p95/p99 de um dos processos).
