"""Ports: o caso de uso depende destes contratos, não do RabbitMQ nem do scikit-learn."""
from typing import Protocol

from app.training.domain import EventoStatus


class PublicadorDeStatus(Protocol):
    def publicar(self, evento: EventoStatus) -> None: ...


class Treinador(Protocol):
    def __call__(self, quantidade: int, versao: str) -> dict:
        """Treina um modelo e devolve os metadados (versão, acurácia, f1_macro...)."""
        ...
