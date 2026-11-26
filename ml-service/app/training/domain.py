"""Domínio do treinamento. Os nomes de status são os mesmos do core-service (contrato da mensagem)."""
from dataclasses import dataclass
from enum import Enum
from uuid import UUID

MIN_AMOSTRAS = 500
MAX_AMOSTRAS = 50_000


class StatusTreinamento(str, Enum):
    PENDENTE = "PENDENTE"
    EM_ANDAMENTO = "EM_ANDAMENTO"
    CONCLUIDO = "CONCLUIDO"
    FALHOU = "FALHOU"


class SolicitacaoInvalida(ValueError):
    """Mensagem da fila que não pode ser processada (vai para a DLQ)."""


@dataclass(frozen=True)
class SolicitacaoTreinamento:
    solicitacao_id: UUID
    descricao: str
    quantidade_amostras: int

    @staticmethod
    def de_mensagem(dados: dict) -> "SolicitacaoTreinamento":
        try:
            solicitacao = SolicitacaoTreinamento(
                solicitacao_id=UUID(str(dados["solicitacaoId"])),
                descricao=str(dados.get("descricao", "")),
                quantidade_amostras=int(dados["quantidadeAmostras"]),
            )
        except (KeyError, ValueError, TypeError) as erro:
            raise SolicitacaoInvalida(f"Mensagem inválida: {dados}") from erro
        if not MIN_AMOSTRAS <= solicitacao.quantidade_amostras <= MAX_AMOSTRAS:
            raise SolicitacaoInvalida(f"Quantidade de amostras fora do limite: {solicitacao.quantidade_amostras}")
        return solicitacao


@dataclass(frozen=True)
class EventoStatus:
    """Atualização de andamento enviada de volta ao core-service."""

    solicitacao_id: UUID
    status: StatusTreinamento
    progresso: int
    mensagem: str
    modelo_versao: str | None = None
    acuracia: float | None = None
    f1_macro: float | None = None

    def para_mensagem(self) -> dict:
        return {
            "solicitacaoId": str(self.solicitacao_id),
            "status": self.status.value,
            "progresso": self.progresso,
            "mensagem": self.mensagem,
            "modeloVersao": self.modelo_versao,
            "acuracia": self.acuracia,
            "f1Macro": self.f1_macro,
        }
