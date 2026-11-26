# Fluxo de Git: branch → pull request → merge pelo tech lead

Regra da AF: **todo mundo commita na própria branch, abre pull request e o tech
lead (Nathan) aprova o merge na `main`.** Ninguém dá push direto na `main`
depois da base.

## Branches

| Branch | Para quê |
|---|---|
| `main` | Sempre roda com `docker compose up --build`. Só recebe merge via PR. |
| `prep/<nome>` | Pacote preparado com o código dos requisitos de cada integrante. |
| `feature/<nome>-<requisitos>` | Branch da integrante, criada a partir da `main`, de onde sai o PR. |

## Passo a passo de cada integrante

Exemplo com a Marisol. Troque o nome e as pastas pelos seus
(veja a tabela em [REQUISITOS-E-DIVISAO.md](REQUISITOS-E-DIVISAO.md)).

1. Configurar o Git com **o seu** nome e e-mail do GitHub (uma vez só):

   ```powershell
   git config --global user.name "Marisol Sobrenome"
   ```

   ```powershell
   git config --global user.email "email-do-github@exemplo.com"
   ```

2. Clonar (ou atualizar) e partir da `main` mais recente:

   ```powershell
   git clone https://github.com/Ntanzi07/intelliform.git
   ```

   ```powershell
   cd intelliform; git checkout main; git pull
   ```

3. Criar a sua branch:

   ```powershell
   git checkout -b feature/marisol-rf02-rnf01
   ```

4. Trazer o código da branch de preparo (copia os arquivos para a sua branch,
   sem trazer o histórico dela). A `prep/<nome>` é a `main` mais o seu trabalho:

   ```powershell
   git fetch origin; git checkout origin/prep/marisol -- .
   ```

   ```powershell
   git status
   ```

   O `git status` mostra os arquivos novos e alterados, que são os da sua parte.
   O que cada um faz está no seu roteiro, `docs/apresentacao/<seu-nome>.md`.

5. Rodar e conferir que tudo sobe:

   ```powershell
   docker compose up --build
   ```

6. Commitar e enviar:

   ```powershell
   git add -A; git commit -m "feat(ml): RF02 classificacao de competencia e RNF01 teste de carga"
   ```

   ```powershell
   git push -u origin feature/marisol-rf02-rnf01
   ```

7. No GitHub, abrir o **Pull Request** da sua branch para a `main`, com o
   título `RF02 + RNF01 — Marisol` e marcar o Nathan como revisor.

8. Nathan revisa, aprova e faz o merge. Depois disso a `prep/marisol` pode ser
   apagada.

## Antes de gravar o vídeo

Cada integrante apresenta o próprio código com câmera aberta. Leia o arquivo
`docs/apresentacao/<seu-nome>.md` (roteiro do que explicar) e rode os testes
da sua parte pelo menos uma vez, para conseguir responder perguntas.

## Proteção da main (configurar no GitHub)

Settings → Branches → *Add branch protection rule* → `main`:

- Require a pull request before merging
- Require approvals: 1
