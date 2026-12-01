"""Testes do RAG sem Ollama e sem banco: os ports são substituídos por implementações falsas."""
import re
import zlib
from pathlib import Path

import numpy as np
import pytest
from fastapi.testclient import TestClient

from app.adapters import api
from app.domain import (
    CursoCandidato,
    PerfilColaborador,
    ServicoDeIAIndisponivel,
    Trecho,
    TrechoRecuperado,
    dividir_markdown,
)
from app.main import app
from app.service import IndexarDocumentos, RecomendarCursos

DOCUMENTOS = Path(__file__).resolve().parents[1] / "data" / "documentos-institucionais"

CATALOGO = [
    CursoCandidato("1", "Lógica de Programação com Java", "Algoritmos e orientação a objetos em Java.", "Programação", "BASICO"),
    CursoCandidato("2", "APIs REST com Spring Boot", "APIs REST, JPA e testes com JUnit.", "Programação", "INTERMEDIARIO"),
    CursoCandidato("3", "Arquitetura de Microsserviços", "API Gateway, RabbitMQ e resiliência.", "Programação", "AVANCADO"),
    CursoCandidato("4", "Introdução à Análise de Dados", "Planilhas, SQL e indicadores.", "Dados", "BASICO"),
    CursoCandidato("5", "Machine Learning com Python", "Modelos supervisionados com scikit-learn.", "Dados", "INTERMEDIARIO"),
    CursoCandidato("6", "Comunicação e Feedback", "Comunicação assertiva e feedback.", "Liderança", "BASICO"),
    CursoCandidato("7", "Segurança da Informação e LGPD", "Princípios da LGPD.", "Compliance", "BASICO"),
]


class EmbeddingsFalsos:
    """Saco de palavras com hashing: textos com palavras em comum ficam próximos."""

    modelo = "falso"

    def gerar(self, textos):
        vetores = []
        for texto in textos:
            v = np.zeros(256)
            for palavra in re.findall(r"\w+", texto.lower()):
                v[zlib.crc32(palavra.encode()) % 256] += 1
            vetores.append((v / (np.linalg.norm(v) or 1)).tolist())
        return vetores


class RepositorioEmMemoria:
    def __init__(self):
        self.itens: dict[str, tuple[Trecho, np.ndarray]] = {}

    def sincronizar(self, trechos, vetores):
        novos = {t.hash: (t, np.array(v)) for t, v in zip(trechos, vetores)}
        removidos = len(set(self.itens) - set(novos))
        inseridos = len(set(novos) - set(self.itens))
        self.itens = novos
        return {"inseridos": inseridos, "removidos": removidos}

    def buscar(self, vetor, quantidade):
        v = np.array(vetor)
        ordenados = sorted(self.itens.values(), key=lambda tv: -float(tv[1] @ v))
        return [TrechoRecuperado(t, round(float(e @ v), 4)) for t, e in ordenados[:quantidade]]

    def resumo(self):
        return []


class LLMFalso:
    modelo = "llm-falso"

    def __init__(self, falhar=False):
        self.falhar = falhar
        self.perguntas = []

    def gerar_json(self, sistema, pergunta):
        self.perguntas.append(pergunta)
        if self.falhar:
            raise ServicoDeIAIndisponivel("LLM fora do ar")
        codigos = re.findall(r"^(C\d+)\. (.+?):", pergunta, flags=re.MULTILINE)
        return {"justificativas": [{"curso": c, "justificativa": f"Indicado pela trilha (T1) para {t}."} for c, t in codigos]}


@pytest.fixture
def repositorio():
    repo = RepositorioEmMemoria()
    IndexarDocumentos(EmbeddingsFalsos(), repo).executar(DOCUMENTOS)
    return repo


def perfil(nivel="BASICO", cargo="Desenvolvedor Júnior", area="Programação", anos=1):
    return PerfilColaborador(cargo, "Tecnologia", anos, nivel, area)


# ---------- divisão dos documentos ----------

def test_divide_markdown_por_secao_mantendo_o_titulo():
    texto = "# Política X\n\n## Objetivo\nTexto do objetivo.\n\n## Regras\nRegra um. Regra dois."
    trechos = dividir_markdown("politica-x", texto)
    assert [(t.documento, t.secao) for t in trechos] == [("Política X", "Objetivo"), ("Política X", "Regras")]


def test_secao_longa_vira_varios_trechos_sem_cortar_frases():
    texto = "# Doc\n## Longa\n" + " ".join(f"Frase número {i} com conteúdo." for i in range(80))
    trechos = dividir_markdown("doc", texto, max_caracteres=300)
    assert len(trechos) > 1
    assert all(len(t.conteudo) <= 300 and t.conteudo.endswith(".") for t in trechos)


# ---------- indexação ----------

def test_indexa_os_documentos_institucionais_e_e_idempotente():
    repo = RepositorioEmMemoria()
    indexar = IndexarDocumentos(EmbeddingsFalsos(), repo)

    primeira = indexar.executar(DOCUMENTOS)
    segunda = indexar.executar(DOCUMENTOS)

    assert primeira["documentos"] == 5
    assert primeira["inseridos"] == primeira["trechos"] >= 15
    assert segunda["inseridos"] == 0 and segunda["removidos"] == 0


# ---------- recomendação (RF03) ----------

def test_iniciante_em_programacao_recebe_o_curso_basico_da_trilha(repositorio):
    rec = RecomendarCursos(EmbeddingsFalsos(), repositorio, LLMFalso()).executar(perfil("BASICO"), CATALOGO, 3)

    titulos = [i.curso.titulo for i in rec.itens]
    assert "Lógica de Programação com Java" in titulos
    assert len(titulos) == 3


def test_avancado_nao_recebe_curso_basico_da_propria_area(repositorio):
    p = perfil("AVANCADO", cargo="Desenvolvedor Sênior", anos=9)
    rec = RecomendarCursos(EmbeddingsFalsos(), repositorio, LLMFalso()).executar(p, CATALOGO, 3)

    titulos = [i.curso.titulo for i in rec.itens]
    assert "Arquitetura de Microsserviços" in titulos
    assert "Lógica de Programação com Java" not in titulos


def test_politica_filtra_niveis_ja_dominados_mesmo_com_catalogo_pequeno(repositorio):
    p = perfil("AVANCADO", cargo="Desenvolvedor Sênior", anos=9)
    rec = RecomendarCursos(EmbeddingsFalsos(), repositorio, LLMFalso()).executar(p, CATALOGO, 10)

    da_area = [i.curso for i in rec.itens if i.curso.area == "Programação"]
    assert [c.nivel for c in da_area] == ["AVANCADO"]
    assert any(i.curso.titulo == "Segurança da Informação e LGPD" for i in rec.itens), "outras áreas continuam"


def test_cada_recomendacao_tem_fonte_dos_documentos(repositorio):
    rec = RecomendarCursos(EmbeddingsFalsos(), repositorio, LLMFalso()).executar(perfil(), CATALOGO, 3)
    assert all(item.fontes and item.fontes[0].documento for item in rec.itens)


def test_justificativa_vem_do_llm_quando_ele_responde(repositorio):
    llm = LLMFalso()
    rec = RecomendarCursos(EmbeddingsFalsos(), repositorio, llm).executar(perfil(), CATALOGO, 2)

    assert rec.gerado_por == "llm"
    assert rec.itens[0].justificativa == f"Indicado pela trilha (T1) para {rec.itens[0].curso.titulo}."
    assert "Trechos dos documentos institucionais" in llm.perguntas[0]


def test_dados_pessoais_nao_vao_para_o_llm(repositorio):
    llm = LLMFalso()
    RecomendarCursos(EmbeddingsFalsos(), repositorio, llm).executar(perfil(), CATALOGO, 2)
    assert "@" not in llm.perguntas[0]


def test_associa_justificativas_mesmo_quando_o_modelo_erra_a_chave():
    from app.domain import CursoRecomendado
    from app.service import _associar_justificativas

    itens = [CursoRecomendado(c, 0.5) for c in CATALOGO[:3]]
    # Resposta real observada do qwen2.5:1.5b: usou "[1]" (marcação de trecho) no lugar do curso
    resposta = {"justificativas": [{"titulo": f"[{i}]", "justificativa": f"texto {i}"} for i in (1, 2, 3)]}
    assert _associar_justificativas(resposta, itens) == ["texto 1", "texto 2", "texto 3"]

    por_titulo = {"justificativas": [{"titulo": CATALOGO[1].titulo, "justificativa": "só o segundo"}]}
    assert _associar_justificativas(por_titulo, itens) == [None, "só o segundo", None]


def test_justificativa_longa_e_cortada_em_duas_frases():
    from app.service import _resumir

    assert _resumir("Primeira frase. Segunda frase! Terceira frase? Quarta.") == "Primeira frase. Segunda frase!"


def test_llm_fora_do_ar_ainda_recomenda_com_justificativa_das_fontes(repositorio):
    rec = RecomendarCursos(EmbeddingsFalsos(), repositorio, LLMFalso(falhar=True)).executar(perfil(), CATALOGO, 3)

    assert rec.gerado_por == "template"
    assert len(rec.itens) == 3
    assert all("Fonte:" in i.justificativa for i in rec.itens)


def test_sem_documentos_indexados_avisa_que_a_ia_nao_esta_pronta():
    with pytest.raises(ServicoDeIAIndisponivel, match="Nenhum documento"):
        RecomendarCursos(EmbeddingsFalsos(), RepositorioEmMemoria(), LLMFalso()).executar(perfil(), CATALOGO, 3)


# ---------- API /v1 ----------

CORPO = {
    "perfil": {"cargo": "Dev", "departamento": "Tecnologia", "anosExperiencia": 1, "nivel": "BASICO", "area": "Programação"},
    "cursos": [{"id": c.id, "titulo": c.titulo, "descricao": c.descricao, "area": c.area, "nivel": c.nivel} for c in CATALOGO],
    "limite": 2,
}


def test_api_recomendar_responde_em_camel_case(repositorio):
    app.dependency_overrides[api.caso_de_uso] = lambda: RecomendarCursos(EmbeddingsFalsos(), repositorio, LLMFalso())
    try:
        resposta = TestClient(app).post("/v1/recomendar", json=CORPO)
    finally:
        app.dependency_overrides.clear()
    assert resposta.status_code == 200
    corpo = resposta.json()
    assert len(corpo["recomendacoes"]) == 2
    assert {"cursoId", "titulo", "justificativa", "fontes"} <= set(corpo["recomendacoes"][0])
    assert corpo["geradoPor"] == "llm"


def test_api_retorna_503_quando_a_ia_nao_esta_pronta():
    app.dependency_overrides[api.caso_de_uso] = lambda: RecomendarCursos(
        EmbeddingsFalsos(), RepositorioEmMemoria(), LLMFalso())
    try:
        resposta = TestClient(app).post("/v1/recomendar", json=CORPO)
    finally:
        app.dependency_overrides.clear()
    assert resposta.status_code == 503


def test_api_rejeita_nivel_invalido(repositorio):
    app.dependency_overrides[api.caso_de_uso] = lambda: RecomendarCursos(EmbeddingsFalsos(), repositorio, LLMFalso())
    corpo = {**CORPO, "perfil": {**CORPO["perfil"], "nivel": "MESTRE"}}
    try:
        assert TestClient(app).post("/v1/recomendar", json=corpo).status_code == 422
    finally:
        app.dependency_overrides.clear()
