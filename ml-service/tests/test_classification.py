import time

import pytest
from fastapi.testclient import TestClient

from app.classification import dataset
from app.classification.domain import Avaliacao, AvaliacaoInvalida, Nivel
from app.classification.latency import MedidorDeLatencia
from app.classification.sklearn_adapter import SklearnClassificador
from app.main import app

client = TestClient(app)

INICIANTE = {"area": "Dados", "anosExperiencia": 0, "notaTeorica": 15, "notaPratica": 10,
             "cursosConcluidos": 0, "autoavaliacao": 1}
ESPECIALISTA = {"area": "Programação", "anosExperiencia": 12, "notaTeorica": 95, "notaPratica": 98,
                "cursosConcluidos": 12, "autoavaliacao": 5}


@pytest.fixture(scope="module")
def classificador(tmp_path_factory):
    return SklearnClassificador(tmp_path_factory.mktemp("modelos"))


def test_dataset_e_deterministico_e_tem_os_tres_niveis():
    x1, y1 = dataset.gerar(500, semente=7)
    x2, y2 = dataset.gerar(500, semente=7)
    assert x1.equals(x2) and y1.equals(y2)
    assert set(y1) == {n.value for n in Nivel}


def test_modelo_treinado_tem_qualidade_minima(classificador):
    metadados = classificador.metadados()
    assert metadados["acuracia"] >= 0.80
    assert metadados["f1_macro"] >= 0.75


def test_extremos_sao_classificados_corretamente(classificador):
    baixo = classificador.classificar(Avaliacao("Dados", 0, 15, 10, 0, 1))
    alto = classificador.classificar(Avaliacao("Programação", 12, 95, 98, 12, 5))
    assert baixo.nivel == Nivel.BASICO
    assert alto.nivel == Nivel.AVANCADO
    assert sum(alto.probabilidades.values()) == pytest.approx(1.0, abs=0.01)


def test_dominio_rejeita_dados_invalidos():
    with pytest.raises(AvaliacaoInvalida, match="Nota teórica"):
        Avaliacao("Dados", 1, 120, 50, 0, 3)
    with pytest.raises(AvaliacaoInvalida, match="Área inválida"):
        Avaliacao("Astrologia", 1, 50, 50, 0, 3)


def test_api_classifica_e_informa_tempo():
    resposta = client.post("/classify", json=ESPECIALISTA)
    assert resposta.status_code == 200
    corpo = resposta.json()
    assert corpo["nivel"] == "AVANCADO"
    assert set(corpo["probabilidades"]) == {"BASICO", "INTERMEDIARIO", "AVANCADO"}
    assert corpo["modeloVersao"]
    assert "X-Tempo-Classificacao-Ms" in resposta.headers


def test_api_rejeita_nota_fora_do_intervalo():
    resposta = client.post("/classify", json={**INICIANTE, "notaPratica": 150})
    assert resposta.status_code == 422


def test_api_rejeita_area_desconhecida():
    resposta = client.post("/classify", json={**INICIANTE, "area": "Astrologia"})
    assert resposta.status_code == 422
    assert "Área inválida" in resposta.json()["detail"]


def test_rnf01_previsao_individual_bem_abaixo_de_2_segundos(classificador):
    """Orçamento: 2 s por consulta com 300 usuários. A previsão isolada precisa ser de poucos ms."""
    avaliacao = Avaliacao("Liderança", 4, 70, 65, 3, 3)
    classificador.classificar(avaliacao)  # aquecimento
    inicio = time.perf_counter()
    for _ in range(100):
        classificador.classificar(avaliacao)
    media_ms = (time.perf_counter() - inicio) * 1000 / 100
    assert media_ms < 50, f"previsão média de {media_ms:.1f} ms"


def test_medidor_calcula_percentis():
    medidor = MedidorDeLatencia()
    for ms in range(1, 101):
        medidor.registrar(float(ms))
    resumo = medidor.resumo()
    assert resumo["amostras"] == 100
    assert 94 <= resumo["p95Ms"] <= 96


def test_endpoints_de_modelo_e_latencia():
    client.post("/classify", json=INICIANTE)
    assert client.get("/model").json()["algoritmo"] == "RandomForestClassifier"
    assert client.get("/metrics/latency").json()["amostras"] >= 1
