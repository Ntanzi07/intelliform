# IntelliForm

Plataforma inteligente de formação corporativa: colaboradores fazem avaliações de
competência, recebem recomendações personalizadas de cursos e acompanham a
própria evolução, com apoio de Machine Learning, RAG e agentes de IA.

Projeto da AF de DevOps e QA (Facens, 2026).

| Integrante | Requisitos |
|---|---|
| Nathan (tech lead) | Base (RF01, RNF05, gateway, compose), **RF04**, **RNF03** |
| Marisol | **RF02**, **RNF01** |
| Amanda | **RF03**, **RNF04** |
| Giulia | **RF05**, **RNF02** |

Detalhes da divisão em [docs/REQUISITOS-E-DIVISAO.md](docs/REQUISITOS-E-DIVISAO.md)
e fluxo de branches em [docs/FLUXO-GIT.md](docs/FLUXO-GIT.md).

## Como rodar

Pré-requisito: Docker Desktop.

```powershell
docker compose up --build
```

| O quê | Endereço |
|---|---|
| Aplicação (frontend) | http://localhost:3000 |
| API Gateway | http://localhost:8080 |
| Painel do RabbitMQ | http://localhost:15672 (intelliform / intelliform) |

Login inicial de administrador: `admin@intelliform.com` / `admin12345`
(definido em `ADMIN_EMAIL` / `ADMIN_PASSWORD`). Qualquer pessoa também pode criar
uma conta de colaborador na tela de login.

Na primeira subida, o contêiner `ollama-init` baixa os modelos de IA (cerca de
1,3 GB). Enquanto isso, cadastro e consulta já funcionam; as funções de IA
respondem assim que o download termina. Variáveis opcionais em
[.env.example](.env.example).

## Problema e requisitos

Uma empresa de educação corporativa precisa de uma plataforma para avaliar
competências, recomendar cursos e acompanhar a evolução dos colaboradores, com
uma equipe técnica pequena mas previsão de crescimento.

| ID | Requisito | Responsável |
|---|---|---|
| RF01 | Cadastro e consulta de colaboradores e cursos | Nathan |
| RF02 | Classificar o nível de competência com ML | Marisol |
| RF03 | Recomendar cursos com RAG sobre documentos institucionais | Amanda |
| RF04 | Agentes de IA coordenam orientação, com autorização do usuário | Nathan |
| RF05 | Acompanhar o andamento das solicitações de treinamento de modelos | Giulia |
| RNF01 | 95% das classificações em até 2 s com 300 usuários simultâneos | Marisol |
| RNF02 | Aceitar solicitações de treinamento com o ML fora do ar | Giulia |
| RNF03 | Proteger dados pessoais e controlar o acesso dos agentes | Nathan |
| RNF04 | IA evolui de forma independente, sem afetar cadastro e consulta | Amanda |
| RNF05 | Custos compatíveis com equipe reduzida | Nathan |

## Arquitetura (modelo C4)

### Nível 1 — Contexto

```mermaid
C4Context
    title IntelliForm — Diagrama de Contexto
    Person(colab, "Colaborador", "Faz avaliações, vê recomendações e acompanha a evolução")
    Person(gestor, "Gestor de RH / T&D", "Cadastra cursos e colaboradores, solicita treinamento de modelos")
    System(intelliform, "IntelliForm", "Plataforma de formação com ML, RAG e agentes de IA")
    System_Ext(docs, "Documentos institucionais", "Políticas, trilhas e catálogos de cursos da empresa")

    Rel(colab, intelliform, "Usa", "HTTPS")
    Rel(gestor, intelliform, "Administra", "HTTPS")
    Rel(intelliform, docs, "Indexa para o RAG")
```

### Nível 2 — Contêineres

```mermaid
C4Container
    title IntelliForm — Diagrama de Contêineres
    Person(user, "Usuário", "Colaborador ou gestor")

    System_Boundary(b, "IntelliForm (docker compose)") {
        Container(front, "Frontend", "React + Vite, nginx", "Telas de cadastro, avaliação, recomendações, agentes e treinamentos")
        Container(gw, "API Gateway", "Spring Cloud Gateway", "Ponto único de entrada, valida JWT e roteia")
        Container(core, "core-service", "Spring Boot, hexagonal", "Colaboradores, cursos, solicitações de treinamento, recomendações")
        Container(agent, "agent-service", "Spring Boot + Spring AI", "Agentes com tools e aprovação do usuário")
        Container(ml, "ml-service", "FastAPI + scikit-learn", "Classifica competência em tempo real")
        Container(worker, "ml-worker", "Python + pika", "Consome a fila e treina modelos em segundo plano")
        Container(rag, "rag-service", "FastAPI", "Indexa documentos e recomenda cursos")
        ContainerQueue(mq, "RabbitMQ", "AMQP", "Filas de treinamento e eventos de status")
        ContainerDb(pg, "PostgreSQL + pgvector", "core_db, agent_db, rag_db", "Um banco lógico por serviço")
        Container(llm, "Ollama", "LLM local", "Chat e embeddings")
    }

    Rel(user, front, "Usa", "HTTPS")
    Rel(front, gw, "Chama a API", "REST/JSON")
    Rel(gw, core, "Roteia /api/core", "REST")
    Rel(gw, agent, "Roteia /api/agents", "REST")
    Rel(gw, ml, "Roteia /api/ml", "REST")
    Rel(gw, rag, "Roteia /api/rag", "REST")
    Rel(core, ml, "Classifica competência", "REST síncrono")
    Rel(core, rag, "Pede recomendação", "REST + circuit breaker")
    Rel(core, mq, "Publica solicitação de treinamento", "AMQP")
    Rel(mq, worker, "Entrega solicitação", "AMQP")
    Rel(worker, mq, "Publica status do treinamento", "AMQP")
    Rel(mq, core, "Entrega status", "AMQP")
    Rel(agent, core, "Tools: consulta e ações aprovadas", "REST")
    Rel(agent, rag, "Tool: recomendar cursos", "REST")
    Rel(agent, llm, "Chat com tool calling", "HTTP")
    Rel(rag, llm, "Embeddings e geração", "HTTP")
    Rel(core, pg, "Lê e grava", "JDBC")
    Rel(agent, pg, "Propostas e auditoria", "JDBC")
    Rel(rag, pg, "Vetores", "pgvector")
```

### Nível 3 — Componentes do core-service

```mermaid
C4Component
    title core-service — Componentes (arquitetura hexagonal)
    Container_Boundary(core, "core-service") {
        Component(web, "Adapters de entrada (web)", "Spring MVC", "Controllers REST")
        Component(listener, "Adapter de entrada (mensageria)", "Spring AMQP", "Recebe eventos de status do treinamento")
        Component(app, "Casos de uso", "application/service", "Cadastrar, consultar, solicitar treinamento, recomendar")
        Component(domain, "Domínio", "Java puro", "Colaborador, Curso, SolicitacaoTreinamento")
        Component(jpa, "Adapter de persistência", "Spring Data JPA", "Implementa os ports de repositório")
        Component(pub, "Adapter de publicação", "Spring AMQP", "Implementa o port de fila de treinamento")
        Component(clients, "Clientes REST", "RestClient + Resilience4j", "Implementam os ports de ML e RAG")
    }
    Rel(web, app, "Chama port/in")
    Rel(listener, app, "Chama port/in")
    Rel(app, domain, "Usa")
    Rel(app, jpa, "port/out")
    Rel(app, pub, "port/out")
    Rel(app, clients, "port/out")
```

### Nível 4 — Código

A estrutura de pacotes do `core-service` está descrita em
[package-info.java](core-service/src/main/java/br/com/intelliform/core/package-info.java).
Cada módulo tem `domain`, `application/port/in`, `application/port/out`,
`application/service` e `adapter/in|out`.

## Serviços

| Serviço | Tecnologia | Responsabilidade |
|---|---|---|
| `frontend` | React, Vite, nginx | Interface; repassa `/api` para o gateway |
| `gateway` | Spring Cloud Gateway | Entrada única, roteamento, validação de JWT, CORS |
| `core-service` | Spring Boot, JPA, Flyway, AMQP | Negócio: colaboradores, cursos, treinamentos, recomendações |
| `agent-service` | Spring Boot, Spring AI, Ollama | Agentes de orientação com tools e aprovação |
| `ml-service` | FastAPI, scikit-learn | Classificação de competência em tempo real |
| `ml-worker` | Python, pika, scikit-learn | Consome a fila e treina modelos em segundo plano |
| `rag-service` | FastAPI, pgvector, Ollama | Indexação de documentos e recomendação por RAG |
| `postgres` | PostgreSQL 16 + pgvector | Dados de cada serviço em bancos separados |
| `rabbitmq` | RabbitMQ 4 | Filas duráveis de treinamento e status |
| `ollama` | Ollama | LLM e embeddings locais, sem custo por chamada |

### API do core-service (via gateway)

| Método e rota | O que faz |
|---|---|
| `POST /api/core/auth/registrar` | Cria conta com papel COLABORADOR |
| `POST /api/core/auth/login` | Devolve o token JWT (válido por 8 h) |
| `GET /api/core/colaboradores?busca=&pagina=&tamanho=` | Lista e busca por nome ou e-mail (RF01) |
| `GET/PUT/DELETE /api/core/colaboradores/{id}` | Consulta, atualiza, remove |
| `POST /api/core/colaboradores` | Cadastra (e-mail único, 409 se repetido) |
| `GET /api/core/cursos?busca=&area=&nivel=` | Lista o catálogo com filtros (RF01) |
| `POST /api/core/cursos`, `GET/PUT/DELETE /api/core/cursos/{id}` | Cadastro do catálogo |

| `POST /api/core/colaboradores/{id}/avaliacoes` | Avalia e classifica a competência com ML (RF02) |
| `GET /api/core/colaboradores/{id}/avaliacoes` | Histórico de avaliações do colaborador |
| `POST /api/core/treinamentos` | Solicita treinamento de modelo; responde **202** na hora (RF05/RNF02) |
| `GET /api/core/treinamentos`, `GET /api/core/treinamentos/{id}` | Andamento e linha do tempo do treinamento (RF05) |
| `GET /api/core/colaboradores/{id}/recomendacoes` | Cursos recomendados por RAG, ou regra básica se a IA cair (RF03/RNF04) |
| `GET /api/core/recomendacoes/ia` | Estado do circuit breaker da IA (CLOSED / OPEN / HALF_OPEN) |

Erros seguem o formato Problem Details (RFC 9457): 400 dados inválidos,
401 login incorreto, 404 não encontrado, 409 duplicado, 503 serviço de IA fora do ar.

### API do ml-service (via gateway)

| Método e rota | O que faz |
|---|---|
| `POST /api/ml/classify` | Classifica o nível de competência (RF02) |
| `GET /api/ml/model` | Versão, algoritmo e métricas do modelo em uso |
| `GET /api/ml/metrics/latency` | p50/p95/p99 das últimas classificações (RNF01) |

### API do rag-service (via gateway)

| Método e rota | O que faz |
|---|---|
| `POST /api/rag/v1/recomendar` | Recomenda cursos do catálogo com RAG (contrato versionado) |
| `GET /api/rag/v1/documentos` | Documentos indexados e estado da indexação |
| `GET /api/rag/v1/buscar?q=` | Só a etapa de busca semântica (retrieval) |

### Teste de carga (RNF01)

```powershell
docker compose --profile load-test run --rm k6
```

Resultado medido com 300 usuários simultâneos: **p95 = 150 ms** (meta: 2 s),
0% de falhas. Detalhes em [load-tests/README.md](load-tests/README.md).

## Microsserviços e gateway

A decisão está registrada em [ADR-001](docs/adr/ADR-001-microsservicos-pragmaticos.md).
Resumo: o negócio fica em **um** serviço (`core-service`) e só os componentes de
IA viram serviços próprios, porque têm tecnologia, carga e ritmo de mudança
diferentes. O **gateway** é a única porta publicada: os serviços internos não
expõem portas no host, então toda chamada passa por autenticação e roteamento
no mesmo lugar.

## Arquitetura hexagonal

Os serviços Java seguem *ports and adapters*: o domínio não conhece Spring,
JPA nem RabbitMQ. Os casos de uso dependem de interfaces (*ports*) e os
detalhes técnicos ficam nos *adapters*. Assim, trocar o ML ou o RAG por outra
implementação muda um adapter, sem tocar no negócio. Os serviços Python seguem
a mesma ideia em `domain/`, `application/` e `adapters/`.

## Comunicação síncrona e assíncrona

| Interação | Tipo | Por quê |
|---|---|---|
| Frontend → gateway → serviços | REST | O usuário espera a resposta na tela |
| core → ml (classificar competência) | REST síncrono | Resposta imediata em até 2 s (RNF01); a inferência é rápida |
| core → rag (recomendar cursos) | REST com circuit breaker | O usuário espera a resposta, mas a falha da IA não pode derrubar o core (RNF04) |
| agent → core / rag (tools) | REST | O agente precisa do resultado para continuar o raciocínio |
| core → ml (solicitar treinamento) | RabbitMQ | Treinar demora; a fila durável guarda o pedido se o ML estiver fora (RNF02) |
| ml → core (status do treinamento) | RabbitMQ | Atualizações chegam conforme o treino avança, sem o core ficar consultando (RF05) |

## Limitações

- Modelos LLM pequenos (1,5B) rodando em CPU: respostas dos agentes podem
  levar alguns segundos e a qualidade é menor que a de modelos na nuvem.
- Um único PostgreSQL e um único RabbitMQ: pontos únicos de falha, aceitáveis
  para o tamanho atual.
- O status do treinamento é eventualmente consistente: a tela consulta a cada 3 s.
- O LLM local de 1,5B (CPU) leva ~10 s por recomendação e às vezes generaliza na justificativa;
  a escolha dos cursos é feita pela busca + regras, não pelo LLM.
- Modelos treinados ficam versionados no volume `ml-modelos-treinados`, mas promover
  uma versão nova para a API de classificação ainda é manual.
- Sem orquestração (Kubernetes) nem observabilidade centralizada.

## Considerações finais

*(a preencher ao final do projeto)*
