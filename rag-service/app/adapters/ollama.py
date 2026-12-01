"""Adapters de saída para o Ollama (LLM local, sem custo por chamada nem chave de API — RNF05)."""
import json
import os

import httpx

from app.domain import ServicoDeIAIndisponivel


class OllamaEmbeddings:
    def __init__(self, url: str | None = None, modelo: str | None = None) -> None:
        self._url = (url or os.getenv("OLLAMA_BASE_URL", "http://localhost:11434")).rstrip("/")
        self.modelo = modelo or os.getenv("OLLAMA_EMBED_MODEL", "nomic-embed-text")
        self._http = httpx.Client(timeout=httpx.Timeout(60.0, connect=3.0))

    def gerar(self, textos: list[str]) -> list[list[float]]:
        try:
            resposta = self._http.post(f"{self._url}/api/embed", json={"model": self.modelo, "input": textos})
            resposta.raise_for_status()
            return resposta.json()["embeddings"]
        except (httpx.HTTPError, KeyError) as erro:
            raise ServicoDeIAIndisponivel(f"Embeddings indisponíveis ({self.modelo}): {erro}") from erro


class OllamaGerador:
    def __init__(self, url: str | None = None, modelo: str | None = None) -> None:
        self._url = (url or os.getenv("OLLAMA_BASE_URL", "http://localhost:11434")).rstrip("/")
        self.modelo = modelo or os.getenv("OLLAMA_CHAT_MODEL", "qwen2.5:1.5b")
        self._http = httpx.Client(timeout=httpx.Timeout(float(os.getenv("RAG_LLM_TIMEOUT", "40")), connect=3.0))

    def gerar_json(self, sistema: str, pergunta: str) -> dict:
        try:
            resposta = self._http.post(
                f"{self._url}/api/chat",
                json={
                    "model": self.modelo,
                    "stream": False,
                    "format": "json",
                    "options": {"temperature": 0.2, "num_predict": 400},
                    "messages": [{"role": "system", "content": sistema}, {"role": "user", "content": pergunta}],
                },
            )
            resposta.raise_for_status()
            return json.loads(resposta.json()["message"]["content"])
        except (httpx.HTTPError, KeyError, json.JSONDecodeError) as erro:
            raise ServicoDeIAIndisponivel(f"LLM indisponível ({self.modelo}): {erro}") from erro
