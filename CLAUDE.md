# IntelliForm — guia para o Claude Code

Contexto compartilhado da equipe. Todo mundo que abrir o Claude Code neste repositório
começa daqui. Responda sempre em **português do Brasil**.

## O projeto

Plataforma de formação corporativa da AF de DevOps e QA (Facens, 2026): cadastro de
colaboradores e cursos, classificação de competência com ML, recomendação de cursos com
RAG, agentes de IA com aprovação do usuário e treinamento de modelos por fila.
Requisitos e quem faz o quê: `docs/REQUISITOS-E-DIVISAO.md`.

| Integrante | Requisitos | Roteiro |
|---|---|---|
| Nathan (tech lead) | Base (RF01, RNF05), RF04, RNF03 | `docs/apresentacao/nathan.md` |
| Marisol | RF02, RNF01 | `docs/apresentacao/marisol.md` |
| Giulia | RF05, RNF02 | `docs/apresentacao/giulia.md` |
| Amanda | RF03, RNF04 | `docs/apresentacao/amanda.md` |

## Como rodar

Só existe um comando aceito pelo professor: `docker compose up --build`.
Front em http://localhost:3000, gateway em http://localhost:8080, RabbitMQ em
http://localhost:15672 (intelliform / intelliform).

Usuários de demonstração: `admin@intelliform.com` / `admin12345`,
`gestor@intelliform.com` / `gestor12345`, `colaborador@intelliform.com` / `colab12345`.

A primeira subida baixa ~3,2 GB de modelos (`ollama-init`). Até terminar, as funções de IA
respondem 503 ou usam fallback; o resto funciona.

## Arquitetura (não mude sem falar com o tech lead)

- **Microsserviços pragmáticos** (ADR em `docs/adr/`): negócio num serviço só (`core-service`),
  IA em serviços separados (`ml-service`, `ml-worker`, `rag-service`, `agent-service`).
- **Gateway** (`gateway/`, Spring Cloud Gateway) é a única porta: valida JWT, aplica papéis por
  rota (`RegrasDeAcesso`) e repassa `X-Usuario-*`. Serviços internos **não publicam porta**.
- **Hexagonal nos serviços Java**: `modulo/domain`, `application/port/in`, `application/port/out`,
  `application/service`, `adapter/in/...`, `adapter/out/...`. Domínio não importa Spring/JPA.
- **Clean architecture nos serviços Python**: `domain.py`, `ports.py`, `service.py`, `adapters/`.
- **REST** quando o usuário espera a resposta; **RabbitMQ** para treinamento (demorado, precisa
  sobreviver a falhas). Justificativa na seção "Comunicação" do README.
- Um PostgreSQL com um banco por serviço: `core_db`, `agent_db`, `rag_db` (pgvector).

## Convenções de código

- Nomes de classes, métodos e mensagens em **português** (`ColaboradorService`, `buscarPorId`).
- Erros HTTP no formato Problem Details; exceções de domínio viram status no `ApiExceptionHandler`.
- Migrations Flyway no core têm dono: V1–V3 base, **V4 Marisol, V5 Giulia, V6 Amanda**.
  Nunca edite uma migration que já foi para a `main`; crie outra.
- Todo código novo vem com teste. Os testes rodam **dentro do build** das imagens:
  JUnit + Mockito (Java), pytest (Python). Se falhar, o `docker compose up --build` falha.
- Java 21, Spring Boot 3.5, Spring AI 1.1, Spring Cloud 2025.0, Python 3.12, React 19 + Vite.

## Fluxo de Git (regra da AF)

- Ninguém dá push na `main`. Cada pessoa trabalha na própria branch e abre **PR para a main**;
  o Nathan aprova. Passo a passo em `docs/FLUXO-GIT.md` (ou use `/meu-pr`).
- Ordem dos PRs: **Marisol → Giulia → Amanda → Nathan** (cada parte depende da anterior).
- Antes de commitar, confira `git status`: nunca commite `.env`, `target/`, `node_modules/`,
  `dist/` ou modelos `.joblib`.
- Mensagens de commit no padrão `tipo(escopo): descrição` (`feat(ml): ...`, `fix(core): ...`).

## Armadilhas que já custaram tempo (não repita)

- **Java chamando FastAPI:** use `HttpClient.Version.HTTP_1_1`. O padrão tenta upgrade h2c,
  o uvicorn recusa e o corpo da requisição some (dava 422/503).
- **curl no Git Bash com acento:** manda o JSON com encoding errado. Use PowerShell
  (`Invoke-RestMethod`) ou `--data-binary @arquivo.json` salvo em UTF-8.
- **Porta 8080 ocupada:** outro projeto Docker na máquina. `docker ps` para achar e parar.
- **React + `scrollIntoView`:** no Chromium novo devolve Promise; efeitos sempre com chaves
  `useEffect(() => { ... }, [])`, nunca devolvendo o resultado de uma chamada.
- **LLM pequeno (Ollama em CPU):** inventa IDs e confunde nomes. Ferramentas do agente recebem
  **nome**, não ID; nomes e descrições de ferramentas importam mais que o prompt.
  A segurança nunca depende do texto do modelo.
- **Outbox de treinamento:** "marcar como enviada" é um UPDATE pontual e o reenvio tem carência
  de 10 s; sem isso a mesma solicitação era treinada duas vezes.
- **Gateway:** testes que chamam a API precisam de token (`/api/core/auth/login`). O k6 já faz
  login no `setup()`.

## Comandos da equipe (digite no Claude Code)

| Comando | Para quê |
|---|---|
| `/subir` | Sobe tudo e confere se cada serviço respondeu |
| `/testar <serviço>` | Roda os testes de um serviço (`core-service`, `ml-service`...) |
| `/meu-pr <nome>` | Guia a integrante: branch, copiar a `prep/<nome>`, testar, commit, PR |
| `/estudar <requisito>` | Explica um requisito e o código dele para a apresentação |
| `/revisar-pr <número>` | Checklist do tech lead antes de aprovar um PR |
| `/testar-ia` | Roteiro de testes dos modelos (ML, RAG e agente) |
