"""Guarda a latência das últimas classificações para acompanhar o RNF01 em tempo real."""
import threading
from collections import deque

import numpy as np


class MedidorDeLatencia:
    def __init__(self, janela: int = 2000) -> None:
        self._amostras: deque[float] = deque(maxlen=janela)
        self._lock = threading.Lock()

    def registrar(self, milissegundos: float) -> None:
        with self._lock:
            self._amostras.append(milissegundos)

    def resumo(self) -> dict:
        with self._lock:
            amostras = np.array(self._amostras)
        if amostras.size == 0:
            return {"amostras": 0, "p50Ms": None, "p95Ms": None, "p99Ms": None}
        p50, p95, p99 = np.percentile(amostras, [50, 95, 99])
        return {
            "amostras": int(amostras.size),
            "p50Ms": round(float(p50), 2),
            "p95Ms": round(float(p95), 2),
            "p99Ms": round(float(p99), 2),
        }
