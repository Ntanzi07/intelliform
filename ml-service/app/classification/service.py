"""Caso de uso: classificar a competência de um colaborador."""
from app.classification.domain import Avaliacao, Classificacao
from app.classification.ports import Classificador


class ClassificarCompetencia:
    def __init__(self, classificador: Classificador) -> None:
        self._classificador = classificador

    def executar(self, avaliacao: Avaliacao) -> Classificacao:
        return self._classificador.classificar(avaliacao)
