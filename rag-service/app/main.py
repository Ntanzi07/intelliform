"""rag-service: recomendação de cursos com RAG sobre documentos institucionais (RF03).

Organização (clean architecture):
    app/domain.py      entidades (Trecho, PerfilColaborador, CursoCandidato...) e divisão de documentos
    app/ports.py       contratos de embeddings, repositório vetorial e LLM
    app/service.py     casos de uso IndexarDocumentos e RecomendarCursos
    app/adapters/      Ollama, pgvector e rotas FastAPI

Aqui só se monta o "container" de dependências e se inicia a indexação em segundo plano.
"""
import logging
import os
import threading
import time
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI

from app.adapters import api
from app.adapters.ollama import OllamaEmbeddings, OllamaGerador
from app.adapters.pgvector_repo import PgVectorRepositorio
from app.domain import ServicoDeIAIndisponivel
from app.service import IndexarDocumentos, RecomendarCursos

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s - %(message)s")
log = logging.getLogger("rag-service")

PASTA_DOCUMENTOS = Path(os.getenv("RAG_DOCUMENTOS", Path(__file__).resolve().parents[1] / "data" / "documentos-institucionais"))

estado = {"status": "aguardando", "erro": None, "resultado": None}


def indexar_em_segundo_plano(indexar: IndexarDocumentos, recomendar: RecomendarCursos) -> None:
    """O modelo de embeddings pode ainda estar baixando; tenta até conseguir. Depois aquece o LLM."""
    while True:
        estado["status"] = "indexando"
        try:
            estado["resultado"] = indexar.executar(PASTA_DOCUMENTOS)
            estado.update(status="pronto", erro=None)
            recomendar.aquecer()
            return
        except ServicoDeIAIndisponivel as erro:
            estado.update(status="aguardando IA", erro=str(erro))
            log.warning("Indexação adiada, nova tentativa em 15 s: %s", erro)
            time.sleep(15)


@asynccontextmanager
async def lifespan(app: FastAPI):
    embeddings, repositorio, gerador = OllamaEmbeddings(), PgVectorRepositorio(), OllamaGerador()
    recomendar = RecomendarCursos(embeddings, repositorio, gerador)
    app.dependency_overrides[api.caso_de_uso] = lambda: recomendar
    app.dependency_overrides[api.repositorio] = lambda: repositorio
    app.dependency_overrides[api.estado_da_indexacao] = lambda: dict(estado)
    if os.getenv("RAG_INDEXAR_AO_INICIAR", "true") == "true":
        threading.Thread(
            target=indexar_em_segundo_plano, args=(IndexarDocumentos(embeddings, repositorio), recomendar),
            daemon=True
        ).start()
    yield


app = FastAPI(title="IntelliForm RAG Service", version="0.2.0", lifespan=lifespan)
app.include_router(api.router)


@app.get("/health")
def health() -> dict:
    return {"status": "UP"}


@app.get("/info")
def info() -> dict:
    return {"service": "rag-service", "status": "UP", "indexacao": estado["status"]}
