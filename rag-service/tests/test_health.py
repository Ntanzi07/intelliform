from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health_responde_up():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json() == {"status": "UP"}


def test_info_identifica_o_servico():
    assert client.get("/info").json()["service"] == "rag-service"
