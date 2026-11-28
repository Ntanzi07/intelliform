"""Adapter de saída: classificador scikit-learn carregado UMA vez em memória.

Ler o modelo do disco a cada requisição custaria dezenas de milissegundos; mantendo-o em
memória, a previsão leva poucos milissegundos, o que sustenta o RNF01 (p95 < 2 s com 300 usuários).
"""
import json
import threading
from pathlib import Path

import joblib
import pandas as pd

from app.classification import dataset, train
from app.classification.domain import Avaliacao, Classificacao, Nivel


class SklearnClassificador:
    def __init__(self, pasta: Path = train.PASTA_MODELOS) -> None:
        self._pasta = pasta
        self._lock = threading.Lock()
        self._pipeline = None
        self._metadados: dict = {}
        self.versao = ""
        self.recarregar()

    def recarregar(self) -> None:
        """Carrega o modelo do disco; se não existir (ex.: rodando local), treina um."""
        arquivo = self._pasta / train.ARQUIVO_MODELO
        if not arquivo.exists():
            train.treinar(self._pasta, versao="v1")
        pipeline = joblib.load(arquivo)
        metadados = json.loads((self._pasta / train.ARQUIVO_METADADOS).read_text(encoding="utf-8"))
        with self._lock:  # troca atômica: requisições em andamento terminam com o modelo antigo
            self._pipeline, self._metadados = pipeline, metadados
            self.versao = metadados["versao"]

    def classificar(self, avaliacao: Avaliacao) -> Classificacao:
        linha = pd.DataFrame(
            [[avaliacao.area, avaliacao.anos_experiencia, avaliacao.nota_teorica, avaliacao.nota_pratica,
              avaliacao.cursos_concluidos, avaliacao.autoavaliacao]],
            columns=dataset.COLUNAS,
        )
        pipeline, versao = self._pipeline, self.versao
        probabilidades = pipeline.predict_proba(linha)[0]
        por_classe = {classe: round(float(p), 4) for classe, p in zip(pipeline.classes_, probabilidades)}
        nivel = max(por_classe, key=por_classe.get)
        return Classificacao(
            nivel=Nivel(nivel),
            confianca=por_classe[nivel],
            probabilidades=por_classe,
            modelo_versao=versao,
        )

    def metadados(self) -> dict:
        return dict(self._metadados)
