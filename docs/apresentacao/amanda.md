# Amanda — RF03 e RNF04

| | |
|---|---|
| **RF03** | Recomendar cursos utilizando informações recuperadas de documentos institucionais por RAG |
| **RNF04** | Permitir a evolução independente dos componentes de IA, sem comprometer as funcionalidades de cadastro e consulta |
| **Branch** | `feature/amanda-rf03-rnf04` |

## Como trazer o código para a sua branch

**Só depois que os PRs da Marisol e da Giulia estiverem na `main`.** Crie a sua branch a partir
da `main` atualizada (veja [FLUXO-GIT.md](../FLUXO-GIT.md)) e rode:

```powershell
git fetch origin; git checkout origin/prep/amanda -- .
```

```powershell
git status
```

Commit sugerido: `feat(rag): RF03 recomendacao de cursos com RAG e RNF04 circuit breaker`

## O que é RAG, em uma frase

Em vez de perguntar direto ao LLM (que inventaria cursos), primeiro **buscamos** nos documentos
da empresa os trechos relevantes (*Retrieval*) e só então pedimos ao LLM que **escreva** a
resposta usando esses trechos (*Augmented Generation*).

```mermaid
sequenceDiagram
    actor U as Usuário
    participant C as core-service
    participant R as rag-service
    participant O as Ollama
    participant V as pgvector
    U->>C: GET /colaboradores/{id}/recomendacoes
    C->>C: perfil = cadastro + última avaliação (sem nome/e-mail)
    C->>R: POST /v1/recomendar (perfil + catálogo) — circuit breaker
    R->>O: embeddings do perfil e dos cursos (nomic-embed-text)
    R->>V: 4 trechos mais parecidos (cosseno)
    R->>R: política filtra + ranking ordena
    R->>O: LLM escreve as justificativas citando T1..T4 (qwen2.5)
    R-->>C: cursos + justificativa + fontes
    C-->>U: origem IA_RAG
    Note over C,R: Se o rag-service falhar: regra básica,<br/>origem REGRA_BASICA, cadastro intacto
```

### 1. Documentos institucionais — `rag-service/data/documentos-institucionais/`

5 arquivos markdown: Política de Desenvolvimento, trilhas de Tecnologia, Dados e Liderança,
Norma de Compliance. Eles são a "base de conhecimento". Para a empresa mudar as regras,
basta editar o markdown e reiniciar o serviço: a indexação é **idempotente** (só insere
trechos novos e remove os que saíram).

### 2. rag-service (FastAPI, clean architecture)

| Arquivo | O que faz |
|---|---|
| `app/domain.py` | `Trecho`, `PerfilColaborador` (sem nome/e-mail), `CursoCandidato`; `dividir_markdown` corta por seção |
| `app/ports.py` | Contratos `GeradorDeEmbeddings`, `RepositorioDeTrechos`, `GeradorDeTexto` |
| `app/service.py` | `IndexarDocumentos` e `RecomendarCursos` (retrieval → política → ranking → geração) |
| `app/adapters/ollama.py` | Embeddings e chat no Ollama local (sem custo por chamada — RNF05) |
| `app/adapters/pgvector_repo.py` | Tabela `trecho` com `vector(768)`, busca por `<=>` (cosseno), advisory lock na indexação |
| `app/adapters/api.py` | Contrato **versionado** `/v1/recomendar`, `/v1/documentos`, `/v1/buscar` |
| `app/main.py` | Indexa em segundo plano (espera o modelo baixar) e aquece o LLM |

**Ranking:** similaridade (curso × perfil) + 0,25 se o curso é citado nos trechos recuperados
+ 0,10 mesma área + 0,15 mesmo nível / 0,10 próximo nível. Antes disso, a **regra da
política** remove cursos de nível já dominado na própria área ("um colaborador avançado não
deve ser direcionado a cursos básicos da própria área").

**Geração:** o LLM só escreve as justificativas, não escolhe os cursos. Se ele falhar ou
responder fora do formato, a justificativa é montada a partir da fonte — a recomendação nunca
deixa de sair.

### 3. core-service — `recomendacao/` (hexagonal) — o RNF04

| Camada | Arquivo | O que faz |
|---|---|---|
| domain | `RegraBasicaDeRecomendacao` | Recomendação **sem IA** pela política (fallback) |
| domain | `PerfilRecomendacao` | Só cargo, departamento, experiência, nível e área |
| port/out | `MotorDeRecomendacao` | O core não sabe que existe Python, pgvector ou Ollama |
| service | `RecomendacaoService` | Monta o perfil (cadastro + última avaliação da Marisol), chama o motor, cai na regra básica se precisar |
| adapter/out/rag | `RagServiceMotor` + `RagServiceConfig` | REST + **circuit breaker** (Resilience4j) |
| adapter/in/web | `RecomendacaoController` | `GET /colaboradores/{id}/recomendacoes`, `GET /recomendacoes/ia` |

**Circuit breaker:** janela das últimas 4 chamadas; se metade falhar, o circuito **abre** e,
por 30 s, o core nem tenta chamar a IA — responde na hora com a regra básica. Depois deixa
1 chamada de teste passar (**meio aberto**); se der certo, **fecha**.

### 4. Tela — `frontend/src/pages/RecomendacoesPage.tsx`

Escolhe o colaborador, gera as recomendações, mostra a justificativa, a fonte (documento e
seção), se veio da IA ou da regra básica e o estado do circuito.

## RNF04: como a IA evolui sem afetar o cadastro

1. **Serviço separado** (`rag-service`) com banco próprio (`rag_db`): pode ser reimplantado,
   trocar de modelo (`OLLAMA_CHAT_MODEL`), de documentos ou de ranking sem tocar no core.
2. **Contrato versionado** `/v1`: enquanto o `/v1` for respeitado, o core não muda. Uma
   mudança incompatível vira `/v2` e as duas convivem.
3. **Port de saída** no core (`MotorDeRecomendacao`): trocar o RAG por outro motor muda só um adapter.
4. **Circuit breaker + fallback:** se a IA cair, a recomendação básica entra e o resto segue.

### Teste ponta a ponta (com o rag-service parado)

| Chamada | Resultado |
|---|---|
| 1ª | 200 com regra básica em 5 s (tempo de perceber que o serviço sumiu) |
| 2ª | circuito **OPEN**; 200 em **0,02 s** |
| 3ª | **bloqueada** sem chamar o RAG; 200 em 0,01 s |
| Cadastro, cursos, avaliação de ML | todos 200/201 normalmente |
| RAG religado | OPEN → HALF_OPEN (30 s) → chamada de teste com IA → **CLOSED** |

## Problemas reais encontrados (bons para contar no vídeo)

1. **O LLM confundia citação com curso.** O qwen2.5 de 1,5B devolvia `"titulo": "[1]"`
   (a marcação do trecho) em vez do nome do curso. Correção: trechos viram `T1..T4`, cursos
   viram `C1..C3`, e a associação aceita código, título ou ordem.
2. **Primeira chamada estourava o timeout** (o Ollama carregava o modelo na memória).
   Correção: o rag-service "aquece" o LLM logo depois de indexar.
3. **Curso básico aparecendo para avançado.** Uma penalidade no ranking não bastava num
   catálogo pequeno. Correção: a regra da política vira **filtro**, não peso.

## Testes

- **pytest (18):** divisão do markdown, indexação idempotente com os documentos reais, básico
  recebe curso básico, avançado nunca recebe básico da área, fontes, LLM usado, dados pessoais
  não vão ao LLM, LLM fora → template, associação robusta, corte em 2 frases, API 200/503/422.
  Usam embeddings, repositório e LLM **falsos** (rodam sem Ollama e sem banco).
- **JUnit (11):** regra básica, serviço (usa última avaliação, sem dados pessoais, fallback),
  adapter com `MockRestServiceServer` incluindo o circuito **abrindo** e bloqueando a 3ª chamada,
  controller.

## Roteiro para o vídeo (~3 min)

1. Mostrar um documento em `data/documentos-institucionais/` e explicar RAG.
2. Abrir http://localhost:8080/api/rag/v1/buscar?q=curso%20obrigatório — o retrieval sozinho.
3. Tela **Recomendações**: gerar para um júnior e para um sênior; mostrar justificativa e fonte.
4. `docker compose stop rag-service` → gerar de novo: aviso de regra básica, selo do circuito
   muda para "IA pausada"; abrir Colaboradores e mostrar que o cadastro funciona.
5. `docker compose start rag-service` → depois de ~30 s volta a "IA disponível".
6. Código: `RecomendarCursos.executar`, `_permitido_pela_politica`, `RagServiceMotor` + `RagServiceConfig`.

**Limitações a citar:** LLM pequeno em CPU (~10 s por recomendação) às vezes cita o trecho
errado ou generaliza; a escolha dos cursos não depende dele, só o texto. Num ambiente com GPU
ou com um modelo maior, basta trocar `OLLAMA_CHAT_MODEL`.
