"""Adapter de entrada: rotas REST do RAG (RF03).

O contrato é versionado (/v1). O rag-service pode trocar de modelo, de banco vetorial ou de
estratégia de ranking sem que o core-service perceba, desde que o /v1 continue igual (RNF04).
"""
import time

from fastapi import APIRouter, Depends, HTTPException, Query
from pydantic import BaseModel, ConfigDict, Field
from pydantic.alias_generators import to_camel

from app.domain import NIVEIS, CursoCandidato, PerfilColaborador, ServicoDeIAIndisponivel
from app.service import RecomendarCursos


class CamelModel(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True)


class PerfilRequest(CamelModel):
    cargo: str = Field(min_length=1, max_length=80)
    departamento: str = Field(min_length=1, max_length=80)
    anos_experiencia: int = Field(ge=0, le=60)
    nivel: str = Field(pattern="|".join(NIVEIS))
    area: str = Field(min_length=1, max_length=40)


class CursoRequest(CamelModel):
    id: str
    titulo: str
    descricao: str
    area: str
    nivel: str = Field(pattern="|".join(NIVEIS))


class RecomendacaoRequest(CamelModel):
    perfil: PerfilRequest
    cursos: list[CursoRequest] = Field(max_length=200)
    limite: int = Field(default=3, ge=1, le=10)


class FonteResponse(CamelModel):
    documento: str
    secao: str
    trecho: str


class ItemResponse(CamelModel):
    curso_id: str
    titulo: str
    justificativa: str
    pontuacao: float
    fontes: list[FonteResponse]


class RecomendacaoResponse(CamelModel):
    recomendacoes: list[ItemResponse]
    gerado_por: str
    modelo: str
    trechos_usados: int
    tempo_ms: float


router = APIRouter(prefix="/v1", tags=["RAG (RF03)"])


def caso_de_uso() -> RecomendarCursos:  # substituído em main.py e nos testes
    raise NotImplementedError


@router.post("/recomendar", response_model=RecomendacaoResponse, response_model_by_alias=True)
def recomendar(request: RecomendacaoRequest, recomendar: RecomendarCursos = Depends(caso_de_uso)):
    inicio = time.perf_counter()
    perfil = PerfilColaborador(**request.perfil.model_dump())
    cursos = [CursoCandidato(**c.model_dump()) for c in request.cursos]
    try:
        resultado = recomendar.executar(perfil, cursos, request.limite)
    except ServicoDeIAIndisponivel as erro:
        raise HTTPException(status_code=503, detail=str(erro)) from erro
    return RecomendacaoResponse(
        recomendacoes=[
            ItemResponse(
                curso_id=i.curso.id,
                titulo=i.curso.titulo,
                justificativa=i.justificativa,
                pontuacao=i.pontuacao,
                fontes=[FonteResponse(documento=f.documento, secao=f.secao, trecho=f.trecho) for f in i.fontes],
            )
            for i in resultado.itens
        ],
        gerado_por=resultado.gerado_por,
        modelo=recomendar.modelo,
        trechos_usados=resultado.trechos_usados,
        tempo_ms=round((time.perf_counter() - inicio) * 1000, 1),
    )


def estado_da_indexacao() -> dict:  # substituído em main.py
    return {}


def repositorio():  # substituído em main.py
    raise NotImplementedError


@router.get("/documentos")
def documentos(estado: dict = Depends(estado_da_indexacao), repo=Depends(repositorio)) -> dict:
    """Documentos indexados e estado da indexação."""
    try:
        lista = repo.resumo()
    except ServicoDeIAIndisponivel as erro:
        raise HTTPException(status_code=503, detail=str(erro)) from erro
    return {"indexacao": estado, "documentos": lista}


@router.get("/buscar")
def buscar(q: str = Query(min_length=3), k: int = Query(default=4, ge=1, le=10),
           recomendar: RecomendarCursos = Depends(caso_de_uso)) -> list[dict]:
    """Mostra só a etapa de Retrieval: os trechos mais parecidos com a pergunta."""
    try:
        return [
            {"documento": r.trecho.documento, "secao": r.trecho.secao, "trecho": r.trecho.conteudo,
             "similaridade": r.similaridade}
            for r in recomendar.buscar(q, k)
        ]
    except ServicoDeIAIndisponivel as erro:
        raise HTTPException(status_code=503, detail=str(erro)) from erro
