"""Port de saída: o caso de uso depende deste contrato, não do scikit-learn."""
from typing import Protocol

from app.classification.domain import Avaliacao, Classificacao


class Classificador(Protocol):
    versao: str

    def classificar(self, avaliacao: Avaliacao) -> Classificacao: ...

    def metadados(self) -> dict: ...
