"""RF05 / RNF02 — treinamento de modelos de forma assíncrona, via RabbitMQ.

Camadas (clean architecture):
    domain.py           status, solicitação e evento de andamento (sem bibliotecas externas)
    ports.py            contratos: publicar status e treinar modelo
    service.py          caso de uso ExecutarTreinamento: treina e informa cada etapa
    rabbit_adapter.py   adapters de entrada (consumidor) e saída (publicador) do RabbitMQ
    worker.py           processo separado que fica escutando a fila (contêiner ml-worker)
"""
