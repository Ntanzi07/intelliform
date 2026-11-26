"""ml-service: classificação de competência (RF02) e treinamento de modelos via fila (RF05/RNF02).

Organização (clean architecture): cada funcionalidade fica em um pacote com
domain (regras), ports (contratos), service (caso de uso) e adapters (FastAPI, scikit-learn, RabbitMQ).
"""
from fastapi import FastAPI

from app.classification.api import router as classificacao_router

app = FastAPI(title="IntelliForm ML Service", version="0.2.0")
app.include_router(classificacao_router)


@app.get("/health")
def health() -> dict:
    return {"status": "UP"}


@app.get("/info")
def info() -> dict:
    return {"service": "ml-service", "status": "UP"}
