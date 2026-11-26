# Marisol — RF02 e RNF01

| | |
|---|---|
| **RF02** | Classificar o nível de competência do colaborador utilizando ML |
| **RNF01** | Responder a 95% das consultas de classificação em até 2 s, sob carga de 300 usuários simultâneos |
| **Branch** | `feature/marisol-rf02-rnf01` |

## Como trazer o código para a sua branch

Depois de criar a sua branch a partir da `main` (veja [FLUXO-GIT.md](../FLUXO-GIT.md)):

```powershell
git fetch origin; git checkout origin/prep/marisol -- .
```

Isso traz todos os arquivos da `prep/marisol` para a sua branch (ela é a `main` mais o
seu trabalho). Confira o que entrou com `git status` antes de commitar.

Commit sugerido: `feat(ml): RF02 classificacao de competencia e RNF01 teste de carga`

## O que foi construído

```mermaid
sequenceDiagram
    actor U as Usuário
    participant F as Frontend
    participant G as Gateway
    participant C as core-service
    participant M as ml-service
    participant DB as PostgreSQL
    U->>F: Preenche a avaliação
    F->>G: POST /api/core/colaboradores/{id}/avaliacoes
    G->>C: POST /colaboradores/{id}/avaliacoes
    C->>DB: Busca colaborador (anos de experiência)
    C->>M: POST /classify (REST síncrono, timeout 1,5 s)
    M-->>C: nível + probabilidades (~10 ms)
    C->>DB: Salva avaliação no histórico
    C-->>F: 201 + nível previsto
```

### 1. Modelo de ML — `ml-service/app/classification/`

| Arquivo | O que faz |
|---|---|
| `domain.py` | Entidades `Avaliacao`, `Classificacao`, `Nivel`. Valida notas 0–100, autoavaliação 1–5, área conhecida. Não usa nenhuma biblioteca. |
| `dataset.py` | Gera 3.000 avaliações sintéticas. O nível vem de uma pontuação ponderada (prática 40%, teoria 35%, experiência, cursos, autoavaliação) **com ruído**, simulando a avaliação de especialistas. |
| `train.py` | Pipeline scikit-learn: `OneHotEncoder` (área) + `StandardScaler` (números) + `RandomForestClassifier`. Separa 80% treino / 20% teste e salva o modelo e as métricas. **Roda no build da imagem.** |
| `sklearn_adapter.py` | Carrega o modelo **uma vez na memória**. Cada previsão leva poucos milissegundos. |
| `ports.py` / `service.py` | O caso de uso depende do contrato `Classificador`, não do scikit-learn (clean architecture). |
| `api.py` | `POST /classify`, `GET /model` (versão e métricas), `GET /metrics/latency` (p50/p95/p99). |

Resultado do treino: **acurácia 82,5%, F1 macro 0,81**. O ruído no dataset é proposital: sem ele, o modelo acertaria 100% e não seria realista.

### 2. Integração no negócio — `core-service/.../avaliacao/` (hexagonal)

- `domain/` — `Avaliacao`, `RespostasAvaliacao`, `ResultadoClassificacao`
- `application/port/out/ClassificadorDeCompetencia` — o core não sabe que existe Python do outro lado
- `adapter/out/ml/MlServiceClassificador` — chamada REST com **timeout de 1,5 s**; se o ML cair, devolve 503 rápido em vez de travar
- `adapter/in/web/AvaliacaoController` — `POST` e `GET /colaboradores/{id}/avaliacoes`
- Flyway `V4__avaliacao.sql` — histórico de avaliações
- Os anos de experiência vêm do **cadastro do colaborador** (RF01), não são digitados de novo

### 3. Tela — `frontend/src/pages/AvaliacoesPage.tsx`

Escolhe o colaborador, preenche notas, vê o nível, a confiança, o tempo de resposta e o histórico.

### 4. RNF01 — `load-tests/classificacao.js` (k6)

```powershell
docker compose --profile load-test run --rm k6
```

Sobe até **300 usuários virtuais** em 20 s, mantém por 1 minuto. Cada usuário classifica, espera de 0,5 a 1,5 s e repete. Os critérios do RNF01 estão no próprio script (`thresholds`).

**Resultado medido (26/11/2026, notebook de desenvolvimento):**

| Métrica | Resultado | Meta |
|---|---|---|
| p95 da classificação | **150 ms** | < 2.000 ms |
| p99 | 183 ms | — |
| Falhas | 0% de 21.300 requisições | < 1% |
| Vazão | ~234 req/s | — |

Por que atende:
1. Modelo carregado em memória (não lê disco por requisição).
2. Floresta pequena (80 árvores, profundidade 10): previsão de poucos ms.
3. **4 processos uvicorn** (`ML_WORKERS`) atendendo em paralelo.
4. Treino feito no build: o serviço já sobe pronto.

## Por que REST síncrono aqui (item g da apresentação)

O usuário está na tela esperando o nível e a previsão leva milissegundos, então a resposta imediata via REST é a escolha certa. Se fosse por fila, o usuário teria que ficar consultando o resultado. Já o **treinamento** de um modelo novo demora e usa fila (RabbitMQ), mas essa parte é da Giulia (RF05/RNF02).

## Testes

- **pytest (ml-service, 12 testes):** dataset determinístico, acurácia ≥ 80%, extremos (BÁSICO/AVANÇADO), validações, API, previsão média < 50 ms.
- **JUnit (core-service, 12 testes novos):** domínio, caso de uso com Mockito (ML fora não salva nada), adapter REST com `MockRestServiceServer`, controller (201, 400, 503).

Rodam automaticamente no `docker compose up --build`: se algum falhar, a imagem não é criada.

## Roteiro para o vídeo (~3 min)

1. Mostrar a tela **Avaliações**: avaliar um colaborador com notas altas e outro com notas baixas.
2. Abrir `http://localhost:8080/api/ml/model` e explicar acurácia e versão do modelo.
3. Mostrar `train.py` (pipeline) e `sklearn_adapter.py` (modelo em memória).
4. Mostrar `MlServiceClassificador.java` (porta e adapter, timeout).
5. Rodar o k6 e mostrar o `p(95)` no resumo.
6. Parar o ML (`docker compose stop ml-service`), tentar avaliar e mostrar o erro amigável (503) enquanto o cadastro continua funcionando.

**Limitação a citar:** o dataset é sintético porque a empresa ainda não tem histórico real. Com dados reais, troca-se só `dataset.py`.
