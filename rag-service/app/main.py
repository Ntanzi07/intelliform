"""rag-service: recomendação de cursos com RAG sobre documentos institucionais (RF03).

Organização (clean architecture simplificada):
    app/domain/        entidades (Documento, Trecho, Recomendacao)
    app/application/   casos de uso (indexar documentos, recomendar cursos)
    app/adapters/      rotas FastAPI, repositório pgvector, cliente Ollama
"""
from fastapi import FastAPI

app = FastAPI(title="IntelliForm RAG Service", version="0.1.0")


@app.get("/health")
def health() -> dict:
    return {"status": "UP"}


@app.get("/info")
def info() -> dict:
    return {"service": "rag-service", "status": "UP"}
