"""Gera o conjunto de treino.

A empresa ainda não tem histórico real de avaliações, então o conjunto é sintético:
cada exemplo recebe um nível a partir de uma pontuação ponderada (prática pesa mais que
teoria) com ruído aleatório, simulando a avaliação de especialistas humanos.
Com dados reais, basta trocar esta função; o treino e a API continuam iguais.
"""
import numpy as np
import pandas as pd

from app.classification.domain import AREAS, Nivel

COLUNAS_NUMERICAS = ["anos_experiencia", "nota_teorica", "nota_pratica", "cursos_concluidos", "autoavaliacao"]
COLUNAS_CATEGORICAS = ["area"]
COLUNAS = COLUNAS_CATEGORICAS + COLUNAS_NUMERICAS

LIMITE_INTERMEDIARIO = 55.0
LIMITE_AVANCADO = 85.0


def pontuacao(df: pd.DataFrame) -> pd.Series:
    """Pontuação de referência (0 a ~128) usada para rotular os exemplos."""
    return (
        0.35 * df["nota_teorica"]
        + 0.40 * df["nota_pratica"]
        + 2.5 * df["anos_experiencia"].clip(upper=12)
        + 1.5 * df["cursos_concluidos"].clip(upper=10)
        + 2.0 * (df["autoavaliacao"] - 1)
    )


def gerar(quantidade: int = 3000, semente: int = 42) -> tuple[pd.DataFrame, pd.Series]:
    rng = np.random.default_rng(semente)
    df = pd.DataFrame(
        {
            "area": rng.choice(AREAS, quantidade),
            "anos_experiencia": rng.integers(0, 21, quantidade),
            "nota_teorica": rng.uniform(0, 100, quantidade).round(1),
            "nota_pratica": rng.uniform(0, 100, quantidade).round(1),
            "cursos_concluidos": rng.integers(0, 16, quantidade),
            "autoavaliacao": rng.integers(1, 6, quantidade),
        }
    )
    ruido = rng.normal(0, 6, quantidade)
    pontos = pontuacao(df) + ruido
    rotulos = np.where(
        pontos < LIMITE_INTERMEDIARIO,
        Nivel.BASICO.value,
        np.where(pontos < LIMITE_AVANCADO, Nivel.INTERMEDIARIO.value, Nivel.AVANCADO.value),
    )
    return df[COLUNAS], pd.Series(rotulos, name="nivel")
