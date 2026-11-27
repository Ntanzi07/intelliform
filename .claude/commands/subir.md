---
description: Sobe o IntelliForm com docker compose e confere se cada serviço respondeu
---

Suba o IntelliForm e confira se está tudo de pé. Responda em português.

1. Mostre em qual branch a pasta está (`git branch --show-current`) e avise: a tela só mostra
   as partes que já estão nesta branch.
2. Veja se a porta 8080 ou 3000 está ocupada por outro contêiner (`docker ps`). Se estiver,
   diga qual projeto é e pergunte antes de parar qualquer coisa.
3. Rode `docker compose up -d --build` em segundo plano. Se o build falhar, mostre qual teste
   ou etapa falhou (os testes rodam dentro do build) e pare.
4. Espere e confira, pelo gateway, `GET http://localhost:8080/api/{core,agents,ml,rag}/info`
   (rotas públicas) e o front em http://localhost:3000.
5. Rode `docker compose ps` e `docker compose logs ollama-init --tail 3` para dizer se os
   modelos de IA já terminaram de baixar.
6. Termine com uma tabela: serviço, estado, observação. Lembre os logins de demonstração
   (estão no CLAUDE.md).
