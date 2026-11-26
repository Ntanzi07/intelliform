# Nathan (tech lead) — RF04 e RNF03

| | |
|---|---|
| **RF04** | Permitir que agentes de IA coordenem atividades de orientação e acompanhamento, com autorização do usuário |
| **RNF03** | Proteger os dados pessoais e controlar o acesso dos agentes às informações e ferramentas |
| **Base** | RF01 (cadastro), RNF05 (custo), gateway, docker compose, README C4 |
| **Branch** | `feature/nathan-rf04-rnf03` (último PR, depois de Marisol, Giulia e Amanda) |

## Visão geral

```mermaid
sequenceDiagram
    actor U as Usuário (GESTOR)
    participant G as Gateway
    participant A as agent-service
    participant L as Ollama (qwen2.5:3b)
    participant C as core-service
    U->>G: POST /api/agents/agente/conversar + JWT
    G->>G: valida JWT, confere papel, remove X-Usuario-* forjado
    G->>A: X-Usuario-Id / Nome / Papel (confiáveis)
    A->>A: ferramentas permitidas p/ GESTOR (6 de 7)
    A->>L: Spring AI: instruções + mensagem + só essas ferramentas
    L-->>A: chamar proporAcompanhamento("Carla Mendes", "2026-12-14", ...)
    A->>A: autoriza de novo + audita + cria PROPOSTA (não executa)
    A->>C: resolve o nome → id (rede interna)
    A-->>U: "Proposta criada, aprove na tela"
    U->>G: POST /api/agents/propostas/{id}/aprovar
    G->>A: (só quem pediu ou ADMIN)
    A->>A: executa: agenda o acompanhamento
```

## RF04 — agentes com autorização do usuário

**agent-service** (Spring Boot + **Spring AI** + Ollama, hexagonal, banco próprio `agent_db`):

| Camada | Arquivo | O que faz |
|---|---|---|
| domain | `PropostaDeAcao` | Ação sugerida pelo agente. Só quem pediu (ou ADMIN) decide; decidida uma vez só |
| domain | `Acompanhamento` | Reunião de orientação agendada após aprovação |
| application | `AgenteService` | Monta as instruções (data de hoje, usuário, ferramentas liberadas) e chama o modelo |
| application | `ExecutorDeFerramentas` | O que cada ferramenta faz de verdade + as proteções do RNF03 |
| application | `PropostaService` | Aprovar = executar (agendar ou pedir retreino ao core); rejeitar = descartar |
| port/out | `ModeloDeLinguagem`, `CorePort`, `Repositorios` | O agente não conhece Spring AI, REST nem JPA |
| adapter/ia | `FerramentasDoAgente` | Os `@Tool` do Spring AI (só delegam ao executor) |
| adapter/ia | `SpringAiModeloDeLinguagem` | `ChatClient` com `toolCallbacks` filtrados e `toolContext` |
| adapter/out/core | `CoreRestAdapter` | Consulta colaboradores, avaliações, recomendações (RAG), treinamentos |
| adapter/in/web | `AgenteController`, `UsuarioDoGateway` | Conversa, propostas, acompanhamentos, auditoria |

**Ferramentas do agente:**

| Ferramenta | Tipo | Papéis |
|---|---|---|
| `listarCatalogoDeCursos` | leitura | todos |
| `consultarColaborador` | leitura (dado pessoal) | ADMIN, GESTOR |
| `recomendarCursos` (usa o RAG da Amanda) | leitura | ADMIN, GESTOR |
| `listarAcompanhamentos` | leitura | ADMIN, GESTOR |
| `proporAcompanhamento` | **escrita → proposta** | ADMIN, GESTOR |
| `consultarTreinamentosDeModelo` (RF05 da Giulia) | leitura | ADMIN |
| `proporRetreinoDoModelo` (dispara a fila da Giulia) | **escrita → proposta** | ADMIN |

O agente **coordena** os outros serviços: consulta o cadastro (RF01), usa a última avaliação
de ML (RF02), pede recomendações ao RAG (RF03) e pode propor um retreino que entra na fila do
RabbitMQ (RF05). Testado ponta a ponta: o ADMIN pediu o retreino ao agente, aprovou, e o
ml-worker começou a treinar.

## RNF03 — proteção de dados e controle de acesso

Camadas de defesa, de fora para dentro:

1. **Gateway valida o JWT** (`AutenticacaoFilter`): sem token, token expirado ou assinado com
   outro segredo → 401. Login e `/info` são as únicas rotas públicas.
2. **Papéis por rota** (`RegrasDeAcesso`): dados de colaboradores só ADMIN/GESTOR; auditoria e
   serviços de IA direto só ADMIN; **o que não está listado é só ADMIN** (menor privilégio).
3. **Anti-falsificação:** o gateway apaga qualquer `X-Usuario-*` vindo de fora antes de repassar.
4. **Serviços internos não publicam porta**: só o gateway é acessível do host.
5. **O LLM só recebe as ferramentas do papel** (`PoliticaDeFerramentas` + filtro no adapter).
6. **Cada ferramenta confere de novo** antes de executar (defesa em profundidade).
7. **Auditoria** de toda tentativa, permitida ou negada, em transação própria (`auditoria_ferramenta`).
8. **Minimização:** o e-mail vai mascarado (`a***@empresa.com`) e IDs nunca vão para o LLM;
   ferramentas recebem o nome e o servidor resolve o ID.
9. **LLM local** (Ollama): nenhum dado sai da infraestrutura da empresa.
10. **Escrita só com aprovação humana** (RF04).

Usuários de demonstração (criados na primeira subida):

| Papel | E-mail | Senha |
|---|---|---|
| ADMIN | admin@intelliform.com | admin12345 |
| GESTOR | gestor@intelliform.com | gestor12345 |
| COLABORADOR | colaborador@intelliform.com | colab12345 |

Resultado medido pelo gateway: sem token 401; token falso 401; COLABORADOR em colaboradores 403,
em cursos 200, criando curso 403, no ML 403; COLABORADOR forjando `X-Usuario-Papel: ADMIN` 403;
GESTOR na auditoria 403; ADMIN 200.

## Problemas reais encontrados (bons para contar no vídeo)

1. **Modelo 1,5B não chamava ferramentas direito** (errava o nome do argumento ou nem chamava).
   Testei o 3B: chama sempre, mas **inventava IDs** (`"ANA001"`). Decisão: ferramentas recebem o
   **nome**, e o servidor resolve o ID — mais confiável e melhor para a privacidade.
2. **Colaborador perguntando da Ana:** o modelo não tinha a ferramenta (dados protegidos), mas
   respondia "aqui estão os cursos que a Ana fez" usando o catálogo. Instruções não resolveram;
   **renomear a ferramenta** para `listarCatalogoDeCursos` com descrição "não informa nada sobre
   pessoas" resolveu. A segurança nunca dependeu do texto do modelo: ele não tinha acesso.
3. **Tela em branco no chat:** no Chromium recente `scrollIntoView` devolve uma Promise, e o React
   tentava usá-la como limpeza do `useEffect`.
4. **k6 parou de funcionar com o JWT** — agora faz login no `setup()`. O RNF01 continua: p95 165 ms.

## Testes

- **Gateway (10 novos):** regras de acesso; 401 sem token, expirado e falsificado; 403 por papel;
  cabeçalho forjado descartado; rota pública sem cabeçalhos de usuário.
- **agent-service (24):** política por papel, mascaramento, quem pode decidir proposta,
  colaborador negado e auditado, e-mail mascarado e sem ID na resposta ao LLM, nome ambíguo,
  agendar só cria proposta, data no passado, gestor sem retreino, aprovar agenda, rejeitar não
  executa, falha registrada, instruções com data e ferramentas, histórico cortado, 401 sem gateway.

## Roteiro para o vídeo (~4 min, você também abre e fecha)

1. Login como **colaborador**: menu reduzido; pedir "Quais cursos de Dados existem?" (funciona) e
   "Me mostre os dados da Ana Souza" (sem acesso). Mostrar no DevTools o 403 em `/api/core/colaboradores`.
2. Login como **gestor**: "Quem é a Ana Souza?" (e-mail mascarado); "Agende um acompanhamento com
   a Carla Mendes na próxima segunda para revisar o PDI" → proposta → **Aprovar** → aparece em
   Acompanhamentos.
3. Login como **admin**: "Proponha um retreino do modelo com 5000 amostras" → aprovar → tela
   Treinamentos mostrando o treino andando (integra com a Giulia).
4. Abrir `/api/agents/auditoria` como admin: tentativas permitidas e negadas.
5. Código: `AutenticacaoFilter`, `RegrasDeAcesso`, `PoliticaDeFerramentas`, `SpringAiModeloDeLinguagem`.
