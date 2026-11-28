"""Caso de uso: executar uma solicitação de treinamento e informar o andamento (RF05)."""
import logging
import time
from collections.abc import Callable

from app.training.domain import EventoStatus, SolicitacaoTreinamento, StatusTreinamento
from app.training.ports import PublicadorDeStatus, Treinador

log = logging.getLogger(__name__)

# Etapas exibidas ao usuário. O treino em si leva ~1 s com os dados sintéticos; a pausa entre etapas
# (ETAPA_SEGUNDOS) deixa o andamento visível na demonstração e simula um treino de verdade.
ETAPAS_PREPARACAO = [
    (10, "Gerando conjunto de dados"),
    (30, "Separando treino e teste"),
    (50, "Treinando o modelo"),
]


class ExecutarTreinamento:
    def __init__(
        self,
        publicador: PublicadorDeStatus,
        treinador: Treinador,
        etapa_segundos: float = 2.0,
        dormir: Callable[[float], None] = time.sleep,
    ) -> None:
        self._publicador = publicador
        self._treinador = treinador
        self._etapa_segundos = etapa_segundos
        self._dormir = dormir

    def executar(self, solicitacao: SolicitacaoTreinamento) -> EventoStatus:
        sid = solicitacao.solicitacao_id
        try:
            for progresso, mensagem in ETAPAS_PREPARACAO:
                self._publicar(EventoStatus(sid, StatusTreinamento.EM_ANDAMENTO, progresso, mensagem))
                self._dormir(self._etapa_segundos)

            versao = f"v-{str(sid)[:8]}"
            metadados = self._treinador(solicitacao.quantidade_amostras, versao)
            self._publicar(EventoStatus(sid, StatusTreinamento.EM_ANDAMENTO, 90, "Avaliando a qualidade do modelo"))
            self._dormir(self._etapa_segundos)

            final = EventoStatus(
                sid,
                StatusTreinamento.CONCLUIDO,
                100,
                f"Modelo {versao} treinado com {solicitacao.quantidade_amostras} amostras",
                modelo_versao=versao,
                acuracia=metadados["acuracia"],
                f1_macro=metadados["f1_macro"],
            )
        except Exception as erro:  # qualquer falha no treino vira status FALHOU para o usuário ver
            log.exception("Falha no treinamento %s", sid)
            final = EventoStatus(sid, StatusTreinamento.FALHOU, 0, f"Falha no treinamento: {erro}")
        self._publicar(final)
        return final

    def _publicar(self, evento: EventoStatus) -> None:
        log.info("Treinamento %s: %s %s%% - %s", evento.solicitacao_id, evento.status.value, evento.progresso,
                 evento.mensagem)
        self._publicador.publicar(evento)
