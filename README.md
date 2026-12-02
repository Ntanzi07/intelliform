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

Usuários criados na primeira subida (um de cada papel, para demonstrar o RNF03):

| Papel | E-mail | Senha | Acesso |
|---|---|---|---|
| ADMIN | admin@intelliform.com | admin12345 | Tudo, inclusive auditoria e retreino de modelos |
| GESTOR | gestor@intelliform.com | gestor12345 | Colaboradores, avaliações, recomendações, treinamentos, agente |
| COLABORADOR | colaborador@intelliform.com | colab12345 | Catálogo de cursos e agente (sem dados de outras pessoas) |

Qualquer pessoa também pode criar uma conta de colaborador na tela de login.

Na primeira subida, o contêiner `ollama-init` baixa os modelos de IA (cerca de
3,2 GB: `qwen2.5:1.5b` para o RAG, `qwen2.5:3b` para os agentes e `nomic-embed-text`). Enquanto isso, cadastro e consulta já funcionam; as funções de IA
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
    Rel(agent, core, "Tools: consulta, recomendação (via RAG) e ações aprovadas", "REST")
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
401 sem login, 403 sem permissão, 404 não encontrado, 409 duplicado, 503 serviço de IA fora do ar.

### API do agent-service (via gateway)

| Método e rota | O que faz |
|---|---|
| `POST /api/agents/agente/conversar` | Conversa com o agente (Spring AI + tools filtradas pelo papel) (RF04) |
| `GET /api/agents/propostas?status=PENDENTE` | Ações sugeridas pelo agente aguardando aprovação |
| `POST /api/agents/propostas/{id}/aprovar` / `rejeitar` | Autorização do usuário: aprovar executa a ação (RF04) |
| `GET /api/agents/acompanhamentos` | Reuniões de acompanhamento agendadas |
| `GET /api/agents/auditoria` | Todo uso de ferramenta pelo agente, permitido ou negado (RNF03, só ADMIN) |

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

O script faz login no `setup()` (o gateway exige JWT). Resultado medido com 300
usuários simultâneos e a segurança ativa: **p95 = 165 ms** (meta: 2 s), 0% de falhas
em 21.144 requisições. Detalhes em [load-tests/README.md](load-tests/README.md).

## Segurança (RNF03)

- O **gateway** valida o JWT de toda requisição (401), confere o papel exigido pela rota (403)
  e repassa o usuário aos serviços em cabeçalhos `X-Usuario-*`, apagando os que vierem de fora.
- **Menor privilégio:** dados de colaboradores só para ADMIN/GESTOR; rota não listada é só ADMIN.
- Só frontend, gateway e painel do RabbitMQ publicam porta; os serviços ficam na rede interna.
- **Agentes:** o LLM só recebe as ferramentas do papel do usuário, cada ferramenta confere de
  novo, toda tentativa vai para a auditoria, e-mails vão mascarados, IDs nunca vão ao modelo,
  e qualquer escrita vira proposta que o usuário aprova.
- LLM e embeddings rodam localmente (Ollama): dados pessoais não saem da infraestrutura.

Detalhes em [docs/apresentacao/nathan.md](docs/apresentacao/nathan.md).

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

## Requisitos arquiteturalmente significativos (ASRs)

| ASR | Decisão que ele forçou na arquitetura |
|---|---|
| **RNF02** — aceitar treinamentos com o ML fora do ar | Integração **assíncrona**: o core grava a solicitação antes de publicar (outbox), a fila RabbitMQ é durável e o `ml-worker` só confirma (ack) depois de treinar. Sem esse requisito, uma chamada REST bastaria. |
| **RNF04** — IA evolui sem comprometer cadastro e consulta | **Organização**: IA em serviços próprios, com banco próprio e contrato versionado (`/v1`); no core, ports de saída + **circuit breaker** e regra básica de fallback. Foi o principal motivo para não ficar num monolito. |
| **RNF03** — proteger dados e controlar o acesso dos agentes | **Segurança**: gateway como única entrada com JWT e papéis por rota; agentes com ferramentas filtradas pelo papel, auditoria, dados mascarados e aprovação humana; LLM local para dados pessoais não saírem da empresa. |

Também pesaram o **RNF01** (modelo carregado em memória e REST síncrono para a classificação)
e o **RNF05** (um PostgreSQL com bancos lógicos, um RabbitMQ, LLM local sem custo por chamada
e tudo num `docker compose`). A decisão principal está no
[ADR-001](docs/adr/ADR-001-microsservicos-pragmaticos.md).

## Limitações

- LLMs pequenos (1,5B e 3B) em CPU: o agente leva de 3 a 25 s por resposta (a primeira
  carrega o modelo) e às vezes escreve frases imprecisas. A segurança e as ações não dependem
  do texto do modelo: ele só vê as ferramentas permitidas e não executa nada sem aprovação.
- Um único PostgreSQL e um único RabbitMQ: pontos únicos de falha, aceitáveis
  para o tamanho atual.
- O status do treinamento é eventualmente consistente: a tela consulta a cada 3 s.
- O LLM local de 1,5B (CPU) leva ~10 s por recomendação e às vezes generaliza na justificativa;
  a escolha dos cursos é feita pela busca + regras, não pelo LLM.
- Modelos treinados ficam versionados no volume `ml-modelos-treinados`, mas promover
  uma versão nova para a API de classificação ainda é manual.
- Dentro da rede do Docker os serviços confiam nos cabeçalhos do gateway (sem mTLS entre serviços).
- O JWT usa segredo compartilhado (HS256) e não tem revogação antes de expirar (8 h).
- Sem orquestração (Kubernetes) nem observabilidade centralizada.

## Considerações finais

O IntelliForm atende os cinco requisitos funcionais e os cinco não funcionais do estudo de
caso com uma arquitetura de **microsserviços pragmática**: o negócio fica num serviço só,
e os componentes de IA (ML, RAG, agentes) são serviços independentes, cada um com o seu ritmo.

O que mais aprendemos:

- **REST e fila resolvem problemas diferentes.** A classificação (milissegundos, usuário
  esperando) é REST; o treinamento (demorado, precisa sobreviver a falhas) é RabbitMQ com outbox.
- **IA falha, e o sistema precisa continuar.** Circuit breaker, regra básica de fallback,
  justificativa por template e propostas com aprovação humana fazem a plataforma funcionar
  mesmo quando o modelo está fora ou erra.
- **Segurança não pode depender do LLM.** O que o agente pode fazer é decidido pelo código
  (papel, ferramentas, auditoria), não pelo que o modelo escreve.
- **Testar de verdade encontra problemas que o teste unitário não pega:** a publicação em dobro
  no treinamento, o LLM confundindo citação com curso, o modelo inventando IDs e o
  `scrollIntoView` que devolve Promise só apareceram rodando o sistema completo.

Testes automatizados (rodam no `docker compose up --build`): 69 JUnit no core-service,
24 no agent-service, 11 no gateway, 20 pytest no ml-service e 18 no rag-service, além do
teste de carga k6.
