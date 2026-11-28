"""Processo que consome a fila de treinamento (contêiner ml-worker).

Uso:  python -m app.training.worker

Por que um processo separado da API: o treino é demorado e pesado; rodando à parte, ele não
disputa CPU com as classificações em tempo real (RNF01) e pode ser parado ou escalado sozinho.

Garantias (RNF02):
- Se este worker estiver fora, as solicitações esperam na fila durável do RabbitMQ.
- O ack só é enviado DEPOIS do treino terminar. Se o worker cair no meio, o RabbitMQ
  devolve a mensagem para a fila e outro worker (ou este, ao voltar) processa de novo.
- prefetch=1: cada worker pega uma solicitação por vez.
"""
import json
import logging
import os
import time

import pika
from pika.exceptions import AMQPConnectionError, ChannelClosedByBroker

from app.classification import train
from app.training.domain import SolicitacaoInvalida, SolicitacaoTreinamento
from app.training.rabbit_adapter import FILA_SOLICITACOES, RabbitPublicadorDeStatus, parametros_conexao
from app.training.service import ExecutarTreinamento

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s - %(message)s")
log = logging.getLogger("ml-worker")

PASTA_MODELOS_TREINADOS = train.PASTA_MODELOS / "treinados"


def treinar_modelo(quantidade: int, versao: str) -> dict:
    """Treinador real: gera os dados, treina e salva o modelo versionado em models/treinados/<versao>."""
    return train.treinar(PASTA_MODELOS_TREINADOS / versao, quantidade=quantidade, versao=versao)


def processar(canal, metodo, _propriedades, corpo: bytes) -> None:
    try:
        solicitacao = SolicitacaoTreinamento.de_mensagem(json.loads(corpo))
    except (SolicitacaoInvalida, json.JSONDecodeError) as erro:
        log.error("Descartando mensagem inválida (vai para a DLQ): %s", erro)
        canal.basic_nack(delivery_tag=metodo.delivery_tag, requeue=False)
        return

    log.info("Recebida solicitação %s (%s amostras)", solicitacao.solicitacao_id, solicitacao.quantidade_amostras)
    caso_de_uso = ExecutarTreinamento(
        RabbitPublicadorDeStatus(canal),
        treinar_modelo,
        etapa_segundos=float(os.getenv("TREINO_ETAPA_SEGUNDOS", "2")),
    )
    caso_de_uso.executar(solicitacao)
    canal.basic_ack(delivery_tag=metodo.delivery_tag)


def main() -> None:
    while True:
        try:
            conexao = pika.BlockingConnection(parametros_conexao())
            canal = conexao.channel()
            canal.basic_qos(prefetch_count=1)
            canal.basic_consume(queue=FILA_SOLICITACOES, on_message_callback=processar)
            log.info("Aguardando solicitações na fila %s", FILA_SOLICITACOES)
            canal.start_consuming()
        except (AMQPConnectionError, ChannelClosedByBroker) as erro:
            # Broker fora do ar ou fila ainda não criada pelo core-service: tenta de novo.
            log.warning("RabbitMQ indisponível (%s). Nova tentativa em 5 s.", erro.__class__.__name__)
            time.sleep(5)


if __name__ == "__main__":
    main()
