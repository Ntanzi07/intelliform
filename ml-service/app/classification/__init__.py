"""RF02 — classificação do nível de competência do colaborador com Machine Learning.

Camadas (clean architecture):
    domain.py              entidades e regras (Avaliacao, Classificacao, Nivel), sem bibliotecas externas
    ports.py               contrato do classificador (o caso de uso depende só disto)
    service.py             caso de uso ClassificarCompetencia
    dataset.py / train.py  geração dos dados de treino e treinamento do modelo
    sklearn_adapter.py     adapter que carrega o modelo scikit-learn em memória
    api.py                 adapter de entrada: rotas FastAPI
    latency.py             medição de latência para acompanhar o RNF01
"""
