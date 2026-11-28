# Giulia — RF05 e RNF02

| | |
|---|---|
| **RF05** | Permitir que o usuário acompanhe o andamento das solicitações de treinamento de modelos |
| **RNF02** | Continuar aceitando solicitações de treinamento quando o serviço de ML estiver temporariamente indisponível |
| **Branch** | `feature/giulia-rf05-rnf02` |

## Como trazer o código para a sua branch

**Só depois que o PR da Marisol estiver na `main`** (a sua parte é construída em cima da dela).
Crie a sua branch a partir da `main` atualizada (veja [FLUXO-GIT.md](../FLUXO-GIT.md)) e rode:

```powershell
git fetch origin; git checkout origin/prep/giulia -- .
```

```powershell
git status
```

Commit sugerido: `feat(treinamento): RF05 acompanhamento de treinamento e RNF02 fila resiliente`

## O que foi construído

```mermaid
sequenceDiagram
    actor U as Usuário
    participant C as core-service
    participant DB as PostgreSQL
    participant Q as RabbitMQ
    participant W as ml-worker
    U->>C: POST /treinamentos
    C->>DB: grava PENDENTE (commit)
    C->>Q: publica em treinamento.solicitacoes (espera confirmação)
    C-->>U: 202 Accepted (na hora)
    Note over Q,W: Se o ml-worker estiver fora,<br/>a mensagem espera na fila durável
    Q->>W: entrega (prefetch 1)
    loop cada etapa
        W->>Q: status EM_ANDAMENTO 10/30/50/90%
        Q->>C: treinamento.status
        C->>DB: atualiza e grava evento
    end
    W->>Q: CONCLUIDO + acurácia/F1
    W->>Q: ack (só agora a mensagem sai da fila)
    U->>C: GET /treinamentos/{id} (a tela consulta a cada 3 s)
```

### 1. core-service — `treinamento/` (hexagonal)

| Camada | Arquivo | O que faz |
|---|---|---|
| domain | `SolicitacaoTreinamento` | **Máquina de estados**: PENDENTE → EM_ANDAMENTO → CONCLUIDO/FALHOU. Ignora eventos repetidos, atrasados ou depois de finalizada (a mensageria entrega "pelo menos uma vez"). |
| domain | `StatusTreinamento`, `EventoTreinamento` | Status e linha do tempo do andamento |
| port/in | `SolicitarTreinamentoUseCase`, `AcompanharTreinamentoUseCase`, `AtualizarStatusTreinamentoUseCase` | O que o mundo externo pode pedir |
| port/out | `FilaDeTreinamento`, `TreinamentoRepository` | O core não sabe que é RabbitMQ nem JPA |
| service | `TreinamentoService` | Grava, publica, reenvia, aplica status |
| adapter/in/web | `TreinamentoController` | `POST` responde **202 Accepted**; `GET` lista e detalha |
| adapter/in/messaging | `StatusTreinamentoListener` | `@RabbitListener` que recebe o andamento |
| adapter/in | `ReenvioAgendado` | `@Scheduled` a cada 5 s (outbox) |
| adapter/out/messaging | `RabbitConfig`, `RabbitFilaDeTreinamento` | Exchange, filas duráveis, DLQ, publisher confirms |
| adapter/out/persistence | `SolicitacaoEntity`, `EventoEntity`... | Flyway `V5__treinamento.sql` |

### 2. ml-service — `app/training/` (contêiner `ml-worker`)

| Arquivo | O que faz |
|---|---|
| `domain.py` | Status, solicitação e evento (mesmo contrato JSON do core) |
| `ports.py` | `PublicadorDeStatus` e `Treinador` |
| `service.py` | Caso de uso `ExecutarTreinamento`: publica cada etapa, treina, publica CONCLUIDO ou FALHOU |
| `rabbit_adapter.py` | Publica status com mensagem persistente |
| `worker.py` | Escuta a fila. **ack só depois de treinar**; reconecta sozinho se o RabbitMQ cair |

O worker é um **processo separado** da API de classificação (mesmo código, outro contêiner):
o treino pesado não rouba CPU das classificações em tempo real da Marisol (RNF01).

### 3. Tela — `frontend/src/pages/TreinamentosPage.tsx`

Solicitar treino, lista com status e barra de progresso, linha do tempo da solicitação
selecionada e métricas do modelo ao concluir. Atualiza sozinha a cada 3 s enquanto houver
algo na fila ou rodando.

## RNF02: três camadas de proteção

| Situação | O que acontece | Testado |
|---|---|---|
| **ml-worker fora do ar** | A mensagem espera na fila durável `treinamento.solicitacoes`. O usuário vê "Na fila". Quando o worker volta, processa tudo. | 3 pedidos aceitos em ~20 ms com o worker parado; fila com as mensagens acumuladas; todos CONCLUIDO depois de religar |
| **Worker cai no meio do treino** | Sem ack, o RabbitMQ devolve a mensagem para a fila e outro worker processa. | Garantido pelo ack manual depois do treino |
| **RabbitMQ fora do ar** | A solicitação já está no banco (gravada **antes** de publicar). O POST responde 202 em ~2 s, e o agendador reenvia quando o broker volta (padrão **outbox**). | POST 202 em 2 s com o RabbitMQ parado; cadastro seguiu funcionando; reenviada e CONCLUIDO depois de religar |

### Bug real encontrado e corrigido nos testes

No primeiro teste ponta a ponta, uma solicitação foi **treinada duas vezes**. O agendador de
reenvio rodou exatamente entre "gravou no banco" e "o broker confirmou", achou a solicitação
"não enviada" e publicou de novo. Correção: o reenvio só pega solicitações com mais de 10 s
(`CARENCIA_REENVIO`). Também por isso "marcar como enviada" é um `UPDATE` só daquela coluna:
salvar a entidade inteira poderia sobrescrever um status EM_ANDAMENTO que já tinha chegado.
Vale contar no vídeo: mostra por que sistemas assíncronos precisam tolerar duplicidade.

## Por que fila aqui e REST na classificação (item g da apresentação)

| | Classificação (Marisol) | Treinamento (Giulia) |
|---|---|---|
| Duração | milissegundos | segundos a minutos |
| Usuário espera? | sim, na tela | não, acompanha depois |
| Se o ML cair | erro 503 rápido | pedido **guardado** e processado depois |
| Comunicação | REST síncrono | RabbitMQ assíncrono |

## Testes

- **JUnit (14 novos):** máquina de estados (ciclo completo, evento atrasado, repetido, após finalizar, falha mantém progresso); serviço (grava antes de publicar, RabbitMQ fora ainda aceita, reenvio, evento ignorado não salva); controller (202 + Location, 400, linha do tempo).
- **pytest (8 novos):** etapas em ordem e progresso nunca volta, erro vira FALHOU, mensagem inválida rejeitada, contrato camelCase, treinador real salva modelo versionado.

## Roteiro para o vídeo (~3 min)

1. Tela **Treinamentos**: solicitar um treino e mostrar a barra andando e a linha do tempo.
2. Painel do RabbitMQ (http://localhost:15672, usuário e senha `intelliform`): mostrar as filas `treinamento.solicitacoes`, `treinamento.status` e as DLQs.
3. **RNF02 ao vivo:** `docker compose stop ml-worker`, solicitar 2 treinos (aceitos na hora, "Na fila"), mostrar as mensagens acumuladas no painel do RabbitMQ, `docker compose start ml-worker` e ver os dois concluírem.
4. Código: `SolicitacaoTreinamento.aplicar()` (máquina de estados), `TreinamentoService.solicitar()` (grava, depois publica), `worker.py` (ack só no final).
5. Contar o bug da duplicidade e a correção.

**Limitação a citar:** o modelo treinado fica salvo e versionado no volume `ml-modelos-treinados`,
mas promover uma versão nova para a API de classificação ainda é manual.
