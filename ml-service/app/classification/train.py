"""Treina o modelo de competência e salva em models/.

Uso:  python -m app.classification.train
Roda no build da imagem Docker, então o serviço sobe com o modelo pronto (RNF01).
"""
import json
from datetime import datetime, timezone
from pathlib import Path

import joblib
from sklearn.compose import ColumnTransformer
from sklearn.ensemble import RandomForestClassifier
from sklearn.metrics import accuracy_score, f1_score
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import OneHotEncoder, StandardScaler

from app.classification import dataset

PASTA_MODELOS = Path(__file__).resolve().parents[2] / "models"
ARQUIVO_MODELO = "competencia.joblib"
ARQUIVO_METADADOS = "competencia.json"


def criar_pipeline() -> Pipeline:
    preprocessamento = ColumnTransformer(
        [
            ("categorias", OneHotEncoder(handle_unknown="ignore"), dataset.COLUNAS_CATEGORICAS),
            ("numeros", StandardScaler(), dataset.COLUNAS_NUMERICAS),
        ]
    )
    # Floresta pequena: boa precisão e previsão de poucos milissegundos por requisição (RNF01).
    modelo = RandomForestClassifier(n_estimators=80, max_depth=10, random_state=42, n_jobs=1)
    return Pipeline([("preprocessamento", preprocessamento), ("modelo", modelo)])


def treinar(pasta: Path = PASTA_MODELOS, quantidade: int = 3000, versao: str | None = None) -> dict:
    x, y = dataset.gerar(quantidade)
    x_treino, x_teste, y_treino, y_teste = train_test_split(x, y, test_size=0.2, random_state=42, stratify=y)

    pipeline = criar_pipeline()
    pipeline.fit(x_treino, y_treino)
    previsto = pipeline.predict(x_teste)

    metadados = {
        "versao": versao or datetime.now(timezone.utc).strftime("v%Y%m%d%H%M%S"),
        "algoritmo": "RandomForestClassifier",
        "treinado_em": datetime.now(timezone.utc).isoformat(),
        "amostras_treino": len(x_treino),
        "amostras_teste": len(x_teste),
        "acuracia": round(float(accuracy_score(y_teste, previsto)), 4),
        "f1_macro": round(float(f1_score(y_teste, previsto, average="macro")), 4),
        "classes": list(pipeline.classes_),
    }

    pasta.mkdir(parents=True, exist_ok=True)
    joblib.dump(pipeline, pasta / ARQUIVO_MODELO)
    (pasta / ARQUIVO_METADADOS).write_text(json.dumps(metadados, indent=2, ensure_ascii=False), encoding="utf-8")
    return metadados


if __name__ == "__main__":
    print(json.dumps(treinar(versao="v1"), indent=2, ensure_ascii=False))
