# IntelliForm — Requisitos e divisão da equipe

Fonte: *Estudo de Caso 1 — Prova AF DevOps e QA (01/12/2026)*.

## Problema

Uma empresa de educação corporativa quer uma plataforma inteligente para formar
profissionais: colaboradores fazem avaliações de competência, recebem
recomendações personalizadas de cursos e acompanham a evolução. A plataforma usa
**Spring Boot** (negócio), **Python** (ML), **RabbitMQ** (mensageria), **REST**
(integração), **RAG** sobre documentos institucionais e **agentes de IA**.
A equipe técnica é pequena, então a operação precisa ser simples, mas os
componentes de IA precisam evoluir de forma independente.

## Requisitos

| ID    | Requisito |
|-------|-----------|
| RF01  | Cadastro e consulta de colaboradores e cursos |
| RF02  | Classificar o nível de competência do colaborador com ML |
| RF03  | Recomendar cursos com informações recuperadas de documentos institucionais (RAG) |
| RF04  | Agentes de IA coordenam orientação e acompanhamento, **com autorização do usuário** |
| RF05  | Usuário acompanha o andamento das solicitações de treinamento de modelos |
| RNF01 | 95% das classificações em até 2 s com 300 usuários simultâneos |
| RNF02 | Continuar aceitando solicitações de treinamento com o serviço de ML fora do ar |
| RNF03 | Proteger dados pessoais e controlar o acesso dos agentes a informações e ferramentas |
| RNF04 | Componentes de IA evoluem de forma independente, sem afetar cadastro e consulta |
| RNF05 | Custos de infraestrutura e operação compatíveis com equipe reduzida |

## Divisão (2 requisitos por integrante)

São 10 requisitos para 4 pessoas. Cada integrante fica com **2 requisitos** que
formam um par coerente (um funcional + o não funcional que ele exige). Os 2
restantes (RF01 e RNF05) são a **base da plataforma** e ficam com o tech lead,
porque todos os outros dependem deles.

| Integrante | Requisitos | Onde fica o código | Branch |
|---|---|---|---|
| **Nathan** (tech lead) | Base: RF01 + RNF05, gateway, docker compose, README C4 | `gateway/`, `core-service/` (colaborador, curso, auth), `docker-compose.yml` | `main` |
| **Nathan** | **RF04** agentes de IA com autorização + **RNF03** segurança e controle de acesso dos agentes | `agent-service/`, filtro JWT no `gateway/` | `feature/nathan-rf04-rnf03` |
| **Marisol** | **RF02** classificação de competência com ML + **RNF01** desempenho (2 s / 300 usuários) | `ml-service/app/classification/`, `core-service/.../avaliacao/`, tela Avaliações, `load-tests/` | `feature/marisol-rf02-rnf01` |
| **Amanda** | **RF03** recomendação de cursos por RAG + **RNF04** evolução independente da IA | `rag-service/` + documentos institucionais, `core-service/.../recomendacao/` (circuit breaker), tela Recomendações | `feature/amanda-rf03-rnf04` |
| **Giulia** | **RF05** acompanhamento das solicitações de treinamento + **RNF02** aceitar solicitações com ML fora | `core-service/.../treinamento/`, `ml-service/app/training/` (contêiner `ml-worker`), tela Treinamentos | `feature/giulia-rf05-rnf02` |

### Como cada par se encaixa

- **Marisol — RF02 + RNF01.** O `ml-service` (FastAPI + scikit-learn) expõe
  `POST /classify` **síncrono via REST**, porque o usuário espera a resposta na
  hora. Para cumprir 2 s, o modelo fica carregado em memória (não lê o disco a
  cada requisição) e o serviço roda com vários workers. Um teste de carga
  (k6) simula 300 usuários e checa o p95.
- **Amanda — RF03 + RNF04.** O `rag-service` (FastAPI + pgvector + embeddings
  no Ollama) indexa os documentos institucionais e recomenda cursos. O
  `core-service` chama o RAG por um *port* com **circuit breaker** e
  *fallback*: se a IA cair, cadastro e consulta continuam funcionando (RNF04).
- **Giulia — RF05 + RNF02.** O `core-service` grava a solicitação de
  treinamento como `PENDENTE` e publica na fila do **RabbitMQ** (assíncrono).
  Se o `ml-service` estiver fora, a mensagem espera na fila durável e a
  solicitação continua sendo aceita (RNF02). O `ml-service` consome, treina e
  publica eventos de status que o `core-service` grava; o usuário acompanha
  na tela (RF05).
- **Nathan — RF04 + RNF03.** O `agent-service` (Spring Boot + **Spring AI** +
  Ollama) tem agentes com *tools* (consultar colaborador, recomendar cursos,
  agendar acompanhamento). Toda ação que altera dados vira uma **proposta**
  que o usuário precisa aprovar antes de executar (RF04). O gateway valida
  JWT, e cada tool tem uma lista de papéis permitidos; os dados pessoais são
  mascarados antes de ir para o LLM (RNF03).

## Ordem de merge na `main`

A ordem evita conflitos, porque cada etapa só adiciona arquivos novos na pasta
de quem fez:

1. **Base** (Nathan) — estrutura, compose, gateway, RF01.
2. **Marisol** — `ml-service/app/classification/`.
3. **Giulia** — `ml-service/app/training/` e `core-service/.../training/`.
4. **Amanda** — `rag-service/` e `core-service/.../recommendation/`.
5. **Nathan** — `agent-service/` e segurança no gateway.

### Versões das migrations (Flyway)

Cada integrante usa um número fixo, para as migrations não colidirem:

| Versão | Dono |
|---|---|
| V1–V3 | Base (Nathan) |
| V4 | Marisol (avaliação) |
| V5 | Giulia (treinamento) |
| V6 | Amanda (recomendação) |
| — | Nathan (agentes): o agent-service tem banco próprio (`agent_db`) e começa no V1 dele |

O roteiro de cada integrante, com a lista exata de pastas a copiar, está em
`docs/apresentacao/<nome>.md`. O fluxo de branches e PR está em [FLUXO-GIT.md](FLUXO-GIT.md).
