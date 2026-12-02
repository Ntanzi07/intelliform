---
description: Guia uma integrante a montar a própria branch a partir da prep e abrir o PR
argument-hint: "[marisol | giulia | amanda]"
---

Ajude a integrante `$ARGUMENTS` a entregar a parte dela seguindo `docs/FLUXO-GIT.md`.
Responda em português, um passo por vez, explicando o que cada comando faz.

Branch de cada uma: marisol → `feature/marisol-rf02-rnf01`, giulia → `feature/giulia-rf05-rnf02`,
amanda → `feature/amanda-rf03-rnf04`. Ordem obrigatória dos PRs: Marisol → Giulia → Amanda.

1. Confira `git config user.name` e `user.email`. Se não forem os da integrante, mostre os
   comandos para ela configurar (não use os dados de outra pessoa).
2. `git fetch origin` e confira se o PR anterior da ordem já está na `main`
   (`git log origin/main --oneline`). Se não estiver, avise e pare.
3. `git checkout main`, `git pull`, `git checkout -b <branch dela>`.
4. `git checkout origin/prep/<nome> -- .` e mostre o `git status`, explicando por alto cada
   arquivo novo ou alterado (use o roteiro `docs/apresentacao/<nome>.md`).
5. Rode `docker compose up --build` (ou `/subir`) e o teste da parte dela no front.
6. Proponha o commit com a mensagem sugerida no roteiro e peça confirmação antes de commitar.
7. Peça confirmação antes do `git push -u origin <branch>`. Depois mostre como abrir o PR para
   a `main` no GitHub, com o título "RFxx + RNFxx — Nome", marcando o Nathan como revisor.

Nunca faça push na `main` nem use `--force`.
