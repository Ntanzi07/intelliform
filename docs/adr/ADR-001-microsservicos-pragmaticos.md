# ADR-001 — Microsserviços pragmáticos com gateway único

**Status:** aceito · **Data:** 2026-11-26

## Contexto

A plataforma mistura negócio estável (cadastro de colaboradores e cursos) com
componentes de IA que mudam rápido (ML, RAG, agentes) e têm perfis de carga e
tecnologia diferentes (Java e Python). A equipe é pequena (RNF05), mas os
componentes de IA precisam evoluir sem derrubar o cadastro (RNF04), o
treinamento precisa continuar aceito com o ML fora do ar (RNF02) e a
classificação precisa responder em até 2 s (RNF01).

## Decisão

Alternativa B (microsserviços) com limites de complexidade, ou seja, uma
arquitetura **híbrida**:

- **Um único serviço de negócio** (`core-service`, Spring Boot, arquitetura
  hexagonal) com os módulos colaborador, curso, treinamento e recomendação.
  O negócio não é quebrado em vários serviços pequenos.
- **Serviços separados só onde a IA exige:** `ml-service` (FastAPI),
  `rag-service` (FastAPI) e `agent-service` (Spring AI).
- **API Gateway** (Spring Cloud Gateway) como ponto único de entrada,
  autenticação JWT e roteamento.
- **REST** quando o usuário espera a resposta; **RabbitMQ** para treinamento
  de modelos (demorado e precisa sobreviver a falhas).
- **Um PostgreSQL** com um banco lógico por serviço e pgvector para o RAG, e
  um Ollama local para os LLMs. Tudo sobe com `docker compose up --build`.

## Justificativa

- Os serviços de IA são implantados e escalados sem tocar no negócio (RNF04, RNF01).
- A fila durável desacopla o pedido de treinamento do ML (RNF02).
- Manter o negócio em um serviço só, com um banco e um compose, segura o custo
  operacional para uma equipe pequena (RNF05).

## Consequências e trade-offs

- **+** Falha na IA não derruba cadastro e consulta; cada parte de IA evolui no seu ritmo.
- **−** Mais peças para operar que um monolito (gateway, broker, 6 contêineres de aplicação).
- **−** O status do treinamento é **eventualmente consistente**: a tela mostra
  `PENDENTE` até o `ml-service` processar a fila.
- **−** Um PostgreSQL compartilhado é ponto único de falha; aceitável no
  tamanho atual, e cada serviço já tem o seu banco lógico para separar depois.
