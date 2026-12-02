---
description: Testa os modelos de IA (classificador de ML, RAG e agente) com casos prontos
---

Teste os três componentes de IA com a aplicação no ar e mostre os resultados em tabelas.
Responda em português. Use PowerShell (`Invoke-RestMethod`) para mandar acentos corretamente.

1. Faça login como admin em `POST /api/core/auth/login` e use o token nas chamadas.
2. **Classificador (RF02):** `GET /api/ml/model` (versão, acurácia) e `POST /api/ml/classify` com
   os casos: iniciante (15/10/0 cursos/autoaval 1), especialista (95/98/12/5), meio-termo
   (65/70/3/3) e fronteira (55/60/2/3). Esperado: Básico, Avançado, Intermediário e confiança
   baixa no último. Mostre também `GET /api/ml/metrics/latency`.
3. **RAG (RF03):** `GET /api/rag/v1/buscar?q=curso obrigatório para todos` (deve achar
   "Cursos obrigatórios") e `GET /api/core/colaboradores/{id}/recomendacoes` para a Ana e para o
   Diego (ids `22222222-0000-0000-0000-000000000001` e `...004`). Confira se não aparece curso
   de nível abaixo na área do colaborador e se cada item tem fonte.
4. **Agente (RF04/RNF03):** `POST /api/agents/agente/conversar` como colaborador
   ("Qual o cargo da Ana Souza?" → sem acesso) e como gestor ("Quem é a Ana Souza?" → e-mail
   mascarado). Mostre as ferramentas usadas em cada resposta.
5. Resuma o que passou e o que não passou. Lembre que o texto do LLM varia; avalie o
   comportamento (ferramenta, permissão, nível), não a frase exata.
