---
description: Checklist do tech lead para revisar um PR antes de aprovar
argument-hint: "[número do PR ou nome da branch]"
---

Revise o PR/branch `$ARGUMENTS` como tech lead. Responda em português.

1. Veja o diff contra a `main` (`gh pr diff` se for número, ou `git diff origin/main...<branch>`).
2. Confira:
   - só mexe nas pastas da pessoa (veja a tabela em `docs/REQUISITOS-E-DIVISAO.md`);
   - nada de `.env`, `target/`, `node_modules/`, `dist/`, `.joblib`;
   - migration Flyway com o número reservado para a pessoa e nenhuma migration antiga alterada;
   - arquitetura hexagonal respeitada (domínio sem Spring/JPA, ports e adapters);
   - testes novos para o código novo;
   - os commits estão no nome da integrante (`git log --format='%an <%ae> %s'`).
3. Faça checkout da branch e rode `docker compose up --build`; o build roda todos os testes.
4. Teste no front o requisito da pessoa (roteiro em `docs/apresentacao/`).
5. Dê o veredito: aprovar ou pedir mudanças, com a lista objetiva do que corrigir.

Não aprove nem faça merge sozinho: só diga o resultado.
