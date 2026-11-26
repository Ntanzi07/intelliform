"""ml-service: classificação de competência (RF02) e treinamento de modelos via fila (RF05/RNF02).

Organização (clean architecture simplificada):
    app/domain/        regras e entidades, sem FastAPI nem RabbitMQ
    app/application/   casos de uso
    app/adapters/      entrada (rotas FastAPI, consumidor RabbitMQ) e saída (repositório de modelos, publisher)
"""
from fastapi import FastAPI

app = FastAPI(title="IntelliForm ML Service", version="0.1.0")


@app.get("/health")
def health() -> dict:
    return {"status": "UP"}


@app.get("/info")
def info() -> dict:
    return {"service": "ml-service", "status": "UP"}
