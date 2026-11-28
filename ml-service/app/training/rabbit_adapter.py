"""Adapters do RabbitMQ (pika). A topologia (exchange, filas, DLQ) é declarada pelo core-service."""
import json
import logging
import os

import pika

from app.training.domain import EventoStatus

log = logging.getLogger(__name__)

EXCHANGE = "intelliform.treinamento"
FILA_SOLICITACOES = "treinamento.solicitacoes"
ROTA_STATUS = "status"


def parametros_conexao() -> pika.ConnectionParameters:
    return pika.ConnectionParameters(
        host=os.getenv("RABBITMQ_HOST", "localhost"),
        port=int(os.getenv("RABBITMQ_PORT", "5672")),
        credentials=pika.PlainCredentials(
            os.getenv("RABBITMQ_USER", "intelliform"), os.getenv("RABBITMQ_PASSWORD", "intelliform")
        ),
        heartbeat=600,  # treino pode demorar; evita o broker derrubar a conexão no meio
        blocked_connection_timeout=300,
    )


class RabbitPublicadorDeStatus:
    """Adapter de saída: publica cada etapa na fila de status, com mensagem persistente."""

    def __init__(self, canal) -> None:
        self._canal = canal

    def publicar(self, evento: EventoStatus) -> None:
        self._canal.basic_publish(
            exchange=EXCHANGE,
            routing_key=ROTA_STATUS,
            body=json.dumps(evento.para_mensagem()).encode("utf-8"),
            properties=pika.BasicProperties(content_type="application/json", delivery_mode=2),
        )
