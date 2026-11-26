"""Adapter de entrada: rotas REST da classificação (RF02).

Comunicação SÍNCRONA: quem pede a classificação (core-service ou o front, via gateway)
espera a resposta na hora, e a previsão leva poucos milissegundos.
"""
import time

from fastapi import APIRouter, HTTPException, Response
from pydantic import BaseModel, ConfigDict, Field
from pydantic.alias_generators import to_camel

from app.classification.domain import Avaliacao, AvaliacaoInvalida
from app.classification.latency import MedidorDeLatencia
from app.classification.service import ClassificarCompetencia
from app.classification.sklearn_adapter import SklearnClassificador


class CamelModel(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True)


class AvaliacaoRequest(CamelModel):
    area: str = Field(examples=["Programação"])
    anos_experiencia: int = Field(ge=0, le=50)
    nota_teorica: float = Field(ge=0, le=100)
    nota_pratica: float = Field(ge=0, le=100)
    cursos_concluidos: int = Field(ge=0, le=200)
    autoavaliacao: int = Field(ge=1, le=5)


class ClassificacaoResponse(CamelModel):
    nivel: str
    confianca: float
    probabilidades: dict[str, float]
    modelo_versao: str
    tempo_ms: float


classificador = SklearnClassificador()
caso_de_uso = ClassificarCompetencia(classificador)
medidor = MedidorDeLatencia()

router = APIRouter(tags=["classificação (RF02)"])


@router.post("/classify", response_model=ClassificacaoResponse, response_model_by_alias=True)
def classificar(request: AvaliacaoRequest, response: Response) -> ClassificacaoResponse:
    inicio = time.perf_counter()
    try:
        avaliacao = Avaliacao(**request.model_dump())
    except AvaliacaoInvalida as erro:
        raise HTTPException(status_code=422, detail=str(erro)) from erro

    resultado = caso_de_uso.executar(avaliacao)
    tempo_ms = round((time.perf_counter() - inicio) * 1000, 2)
    medidor.registrar(tempo_ms)
    response.headers["X-Tempo-Classificacao-Ms"] = str(tempo_ms)
    return ClassificacaoResponse(
        nivel=resultado.nivel.value,
        confianca=resultado.confianca,
        probabilidades=resultado.probabilidades,
        modelo_versao=resultado.modelo_versao,
        tempo_ms=tempo_ms,
    )


@router.get("/model")
def modelo() -> dict:
    """Versão e métricas de qualidade do modelo em uso."""
    return classificador.metadados()


@router.get("/metrics/latency")
def latencia() -> dict:
    """p50/p95/p99 das últimas classificações deste processo (RNF01)."""
    return medidor.resumo()
