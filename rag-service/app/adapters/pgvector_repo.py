"""Adapter de saída: trechos e vetores no PostgreSQL com a extensão pgvector."""
import os

import numpy as np
import psycopg
from pgvector.psycopg import register_vector

from app.domain import ServicoDeIAIndisponivel, Trecho, TrechoRecuperado

LOCK_INDEXACAO = 424242


def _dsn() -> str:
    return (
        f"host={os.getenv('DB_HOST', 'localhost')} port={os.getenv('DB_PORT', '5432')} "
        f"dbname={os.getenv('DB_NAME', 'rag_db')} user={os.getenv('DB_USER', 'intelliform')} "
        f"password={os.getenv('DB_PASSWORD', 'intelliform')} connect_timeout=3"
    )


class PgVectorRepositorio:
    def __init__(self, dsn: str | None = None) -> None:
        self._dsn = dsn or _dsn()
        self._dimensao: int | None = None

    def _conectar(self) -> psycopg.Connection:
        try:
            conexao = psycopg.connect(self._dsn, autocommit=True)
        except psycopg.OperationalError as erro:
            raise ServicoDeIAIndisponivel(f"Banco vetorial indisponível: {erro}") from erro
        register_vector(conexao)
        return conexao

    def _garantir_tabela(self, conexao: psycopg.Connection, dimensao: int) -> None:
        conexao.execute("CREATE EXTENSION IF NOT EXISTS vector")
        conexao.execute(
            f"""CREATE TABLE IF NOT EXISTS trecho (
                id BIGSERIAL PRIMARY KEY,
                documento TEXT NOT NULL,
                secao TEXT NOT NULL,
                conteudo TEXT NOT NULL,
                hash TEXT NOT NULL UNIQUE,
                embedding vector({dimensao}) NOT NULL
            )"""
        )

    def sincronizar(self, trechos: list[Trecho], vetores: list[list[float]]) -> dict:
        """Insere trechos novos e remove os que saíram dos documentos. Idempotente."""
        with self._conectar() as conexao:
            # Os processos uvicorn indexam ao subir; o lock evita que dois criem a tabela ao mesmo tempo.
            conexao.execute("SELECT pg_advisory_lock(%s)", (LOCK_INDEXACAO,))
            try:
                self._garantir_tabela(conexao, len(vetores[0]))
                hashes = [t.hash for t in trechos]
                removidos = conexao.execute("DELETE FROM trecho WHERE NOT (hash = ANY(%s))", (hashes,)).rowcount
                inseridos = 0
                for trecho, vetor in zip(trechos, vetores):
                    inseridos += conexao.execute(
                        """INSERT INTO trecho (documento, secao, conteudo, hash, embedding)
                           VALUES (%s, %s, %s, %s, %s) ON CONFLICT (hash) DO NOTHING""",
                        (trecho.documento, trecho.secao, trecho.conteudo, trecho.hash, np.array(vetor)),
                    ).rowcount
            finally:
                conexao.execute("SELECT pg_advisory_unlock(%s)", (LOCK_INDEXACAO,))
        return {"inseridos": inseridos, "removidos": removidos}

    def buscar(self, vetor: list[float], quantidade: int) -> list[TrechoRecuperado]:
        """Busca por similaridade de cosseno (operador <=> do pgvector)."""
        with self._conectar() as conexao:
            try:
                linhas = conexao.execute(
                    """SELECT documento, secao, conteudo, 1 - (embedding <=> %s) AS similaridade
                       FROM trecho ORDER BY embedding <=> %s LIMIT %s""",
                    (np.array(vetor), np.array(vetor), quantidade),
                ).fetchall()
            except psycopg.errors.UndefinedTable:
                return []
        return [TrechoRecuperado(Trecho(d, s, c), round(float(sim), 4)) for d, s, c, sim in linhas]

    def resumo(self) -> list[dict]:
        with self._conectar() as conexao:
            try:
                linhas = conexao.execute(
                    "SELECT documento, count(*) FROM trecho GROUP BY documento ORDER BY documento"
                ).fetchall()
            except psycopg.errors.UndefinedTable:
                return []
        return [{"documento": d, "trechos": n} for d, n in linhas]
