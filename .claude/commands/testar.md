---
description: Roda os testes automatizados de um serviço (ou de todos)
argument-hint: "[core-service | gateway | agent-service | ml-service | rag-service | todos]"
---

Rode os testes do serviço `$ARGUMENTS` (se vazio, pergunte qual; "todos" roda todos). Responda em português.

- Serviços Java (`core-service`, `gateway`, `agent-service`): rode o Maven num contêiner, sem
  precisar de Maven instalado, reaproveitando o cache `intelliform-m2`:
  `docker run --rm -v intelliform-m2:/root/.m2 -v "<pasta do serviço>:/app" -w /app maven:3.9-eclipse-temurin-21 mvn -B test`
  (no Windows, passe o caminho absoluto da pasta).
- Serviços Python (`ml-service`, `rag-service`):
  `docker compose run --rm --no-deps <serviço> python -m pytest -v`

Mostre um resumo por classe/arquivo de teste (quantos passaram) e, se algo falhar, o nome do
teste, a mensagem de erro e o trecho de código envolvido, com uma explicação simples do porquê.
Não altere código sem perguntar.
