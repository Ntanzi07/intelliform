"""Ports (contratos). Os casos de uso dependem disto; Ollama e pgvector são só uma implementação."""
from typing import Protocol

from app.domain import Trecho, TrechoRecuperado


class GeradorDeEmbeddings(Protocol):
    modelo: str

    def gerar(self, textos: list[str]) -> list[list[float]]: ...


class RepositorioDeTrechos(Protocol):
    def sincronizar(self, trechos: list[Trecho], vetores: list[list[float]]) -> dict: ...

    def buscar(self, vetor: list[float], quantidade: int) -> list[TrechoRecuperado]: ...

    def resumo(self) -> list[dict]: ...


class GeradorDeTexto(Protocol):
    modelo: str

    def gerar_json(self, sistema: str, pergunta: str) -> dict: ...
