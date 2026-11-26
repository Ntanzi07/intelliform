"""Entidades do domínio de classificação de competência. Não dependem de FastAPI nem de scikit-learn."""
from dataclasses import dataclass, field
from enum import Enum

AREAS = ("Programação", "Dados", "Liderança", "Compliance", "Outra")


class Nivel(str, Enum):
    BASICO = "BASICO"
    INTERMEDIARIO = "INTERMEDIARIO"
    AVANCADO = "AVANCADO"


class AvaliacaoInvalida(ValueError):
    """Dados da avaliação fora das regras de negócio."""


@dataclass(frozen=True)
class Avaliacao:
    """Respostas de uma avaliação de competência de um colaborador."""

    area: str
    anos_experiencia: int
    nota_teorica: float  # prova teórica, 0 a 100
    nota_pratica: float  # desafio prático, 0 a 100
    cursos_concluidos: int
    autoavaliacao: int  # 1 (iniciante) a 5 (especialista)

    def __post_init__(self) -> None:
        if self.area not in AREAS:
            raise AvaliacaoInvalida(f"Área inválida: {self.area}. Use uma de {', '.join(AREAS)}")
        if not 0 <= self.anos_experiencia <= 50:
            raise AvaliacaoInvalida("Anos de experiência deve estar entre 0 e 50")
        for nome, nota in (("Nota teórica", self.nota_teorica), ("Nota prática", self.nota_pratica)):
            if not 0 <= nota <= 100:
                raise AvaliacaoInvalida(f"{nome} deve estar entre 0 e 100")
        if not 0 <= self.cursos_concluidos <= 200:
            raise AvaliacaoInvalida("Cursos concluídos deve estar entre 0 e 200")
        if not 1 <= self.autoavaliacao <= 5:
            raise AvaliacaoInvalida("Autoavaliação deve estar entre 1 e 5")


@dataclass(frozen=True)
class Classificacao:
    """Resultado do modelo: nível previsto, confiança e probabilidade de cada nível."""

    nivel: Nivel
    confianca: float
    probabilidades: dict[str, float] = field(default_factory=dict)
    modelo_versao: str = ""
