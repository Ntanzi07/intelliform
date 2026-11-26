"""Casos de uso do RAG (RF03): indexar documentos institucionais e recomendar cursos.

RAG = Retrieval-Augmented Generation:
  1. Retrieval   — transforma o perfil em vetor e busca os trechos mais parecidos no pgvector.
  2. Ranking     — ordena os cursos do catálogo por similaridade com o perfil e com os trechos,
                   nível adequado e menção explícita nos documentos. Determinístico e explicável.
  3. Generation  — o LLM escreve a justificativa de cada curso, citando os trechos recuperados.
Se o LLM falhar, a recomendação continua: a justificativa é montada a partir das fontes.
"""
import logging
import re
from pathlib import Path

import numpy as np

from app.domain import (
    NIVEIS,
    ROTULOS_NIVEL,
    CursoCandidato,
    CursoRecomendado,
    Fonte,
    PerfilColaborador,
    Recomendacao,
    ServicoDeIAIndisponivel,
    TrechoRecuperado,
    dividir_markdown,
)
from app.ports import GeradorDeEmbeddings, GeradorDeTexto, RepositorioDeTrechos

log = logging.getLogger(__name__)

TRECHOS_RECUPERADOS = 4
BONUS_CITADO_NOS_DOCUMENTOS = 0.25
BONUS_MESMA_AREA = 0.10
BONUS_NIVEL = {0: 0.15, 1: 0.10}  # mesmo nível ou o próximo
PENALIDADE_NIVEL_ABAIXO = -0.20  # curso de nível abaixo, em outra área
MAX_FRASES_JUSTIFICATIVA = 2

SISTEMA = (
    "Você é o orientador de carreira de uma empresa. Use apenas as informações dos trechos dos "
    "documentos institucionais fornecidos. Responda somente com JSON válido, em português do Brasil."
)


class IndexarDocumentos:
    def __init__(self, embeddings: GeradorDeEmbeddings, repositorio: RepositorioDeTrechos) -> None:
        self._embeddings = embeddings
        self._repositorio = repositorio

    def executar(self, pasta: Path) -> dict:
        trechos = []
        for arquivo in sorted(pasta.glob("*.md")):
            trechos.extend(dividir_markdown(arquivo.stem, arquivo.read_text(encoding="utf-8")))
        if not trechos:
            return {"documentos": 0, "trechos": 0, "inseridos": 0, "removidos": 0}
        vetores = self._embeddings.gerar([t.texto_para_embedding for t in trechos])
        resultado = self._repositorio.sincronizar(trechos, vetores)
        resultado["documentos"] = len({t.documento for t in trechos})
        resultado["trechos"] = len(trechos)
        log.info("Indexação concluída: %s", resultado)
        return resultado


class RecomendarCursos:
    def __init__(
        self,
        embeddings: GeradorDeEmbeddings,
        repositorio: RepositorioDeTrechos,
        gerador: GeradorDeTexto,
    ) -> None:
        self._embeddings = embeddings
        self._repositorio = repositorio
        self._gerador = gerador

    @property
    def modelo(self) -> str:
        return self._gerador.modelo

    def buscar(self, pergunta: str, quantidade: int = TRECHOS_RECUPERADOS) -> list[TrechoRecuperado]:
        """Só a etapa de Retrieval, útil para depurar e para a apresentação."""
        return self._repositorio.buscar(self._embeddings.gerar([pergunta])[0], quantidade)

    def executar(self, perfil: PerfilColaborador, cursos: list[CursoCandidato], limite: int = 3) -> Recomendacao:
        if not cursos:
            return Recomendacao([], "template", 0)

        # 1. Retrieval: perfil + cursos em uma única chamada de embeddings
        vetores = self._embeddings.gerar([perfil.como_pergunta()] + [c.texto for c in cursos])
        vetor_perfil, vetores_cursos = np.array(vetores[0]), [np.array(v) for v in vetores[1:]]
        recuperados = self._repositorio.buscar(vetores[0], TRECHOS_RECUPERADOS)
        if not recuperados:
            raise ServicoDeIAIndisponivel("Nenhum documento institucional indexado ainda")

        # 2. Regra de negócio + ranking: a política filtra, a similaridade ordena
        itens = [
            self._pontuar(perfil, curso, vetor, vetor_perfil, recuperados)
            for curso, vetor in zip(cursos, vetores_cursos)
            if _permitido_pela_politica(perfil, curso)
        ]
        escolhidos = sorted(itens, key=lambda i: i.pontuacao, reverse=True)[:limite]

        # 3. Generation
        gerado_por = self._justificar(perfil, escolhidos, recuperados)
        return Recomendacao(escolhidos, gerado_por, len(recuperados))

    def _pontuar(
        self,
        perfil: PerfilColaborador,
        curso: CursoCandidato,
        vetor_curso: np.ndarray,
        vetor_perfil: np.ndarray,
        recuperados: list[TrechoRecuperado],
    ) -> CursoRecomendado:
        pontos = _cosseno(vetor_curso, vetor_perfil)
        fontes = [
            Fonte(r.trecho.documento, r.trecho.secao, r.trecho.conteudo)
            for r in recuperados
            if curso.titulo.lower() in r.trecho.conteudo.lower()
        ]
        if fontes:
            pontos += BONUS_CITADO_NOS_DOCUMENTOS
        if curso.area.lower() == perfil.area.lower():
            pontos += BONUS_MESMA_AREA
        diferenca = NIVEIS.index(curso.nivel) - NIVEIS.index(perfil.nivel)
        pontos += PENALIDADE_NIVEL_ABAIXO if diferenca < 0 else BONUS_NIVEL.get(diferenca, 0.0)
        if not fontes:
            melhor = recuperados[0].trecho
            fontes = [Fonte(melhor.documento, melhor.secao, melhor.conteudo)]
        return CursoRecomendado(curso, round(float(pontos), 4), fontes)

    def _justificar(
        self, perfil: PerfilColaborador, itens: list[CursoRecomendado], recuperados: list[TrechoRecuperado]
    ) -> str:
        # Trechos marcados como T1..Tn e cursos como C1..Cn: com números puros ([1], [2]) o modelo
        # pequeno confundia a citação do trecho com a identificação do curso.
        trechos = "\n".join(
            f"T{i}. ({r.trecho.documento} — {r.trecho.secao}) {r.trecho.conteudo}" for i, r in enumerate(recuperados, 1)
        )
        cursos = "\n".join(f"C{i}. {item.curso.titulo}: {item.curso.descricao}" for i, item in enumerate(itens, 1))
        pergunta = (
            f"Perfil do colaborador: {perfil.como_pergunta()}\n\n"
            f"Trechos dos documentos institucionais:\n{trechos}\n\n"
            f"Cursos selecionados:\n{cursos}\n\n"
            "Para cada curso (C1, C2...), escreva uma justificativa de no máximo 2 frases explicando por que ele "
            "é indicado para este perfil, citando o trecho usado entre parênteses, por exemplo (T1). Formato: "
            '{"justificativas": [{"curso": "C1", "justificativa": "..."}]}'
        )
        try:
            resposta = self._gerador.gerar_json(SISTEMA, pergunta)
            textos = _associar_justificativas(resposta, itens)
        except ServicoDeIAIndisponivel as erro:
            log.warning("LLM indisponível, usando justificativa por template: %s", erro)
            textos = [None] * len(itens)

        for item, texto in zip(itens, textos):
            item.justificativa = texto or _justificativa_template(perfil, item)
        return "llm" if any(textos) else "template"

    def aquecer(self) -> None:
        """Carrega o LLM na memória do Ollama, para a primeira recomendação não pagar esse tempo."""
        try:
            self._gerador.gerar_json("Responda com JSON.", '{"ok": true}')
        except ServicoDeIAIndisponivel as erro:
            log.warning("Aquecimento do LLM falhou: %s", erro)


def _associar_justificativas(resposta: dict, itens: list[CursoRecomendado]) -> list[str | None]:
    """Liga cada justificativa ao curso pelo código (C1), pelo título ou, em último caso, pela ordem."""
    lista = [j for j in resposta.get("justificativas", []) if isinstance(j, dict) and j.get("justificativa")]
    textos: list[str | None] = [None] * len(itens)
    sem_par = []
    for j in lista:
        chave = str(j.get("curso") or j.get("titulo") or "").strip().lower().strip("[]()")
        indice = next(
            (i for i, item in enumerate(itens) if chave in (f"c{i + 1}", item.curso.titulo.lower())), None
        )
        texto = _resumir(str(j["justificativa"]))
        if indice is not None and textos[indice] is None:
            textos[indice] = texto
        else:
            sem_par.append(texto)
    if len(lista) == len(itens):  # mesma quantidade: completa as lacunas pela ordem
        for i in range(len(textos)):
            if textos[i] is None and sem_par:
                textos[i] = sem_par.pop(0)
    return textos


def _resumir(texto: str, max_frases: int = MAX_FRASES_JUSTIFICATIVA) -> str:
    """O modelo pequeno nem sempre respeita o limite pedido; corta nas primeiras frases."""
    frases = re.split(r"(?<=[.!?])\s+", " ".join(texto.split()))
    return " ".join(frases[:max_frases])


def _permitido_pela_politica(perfil: PerfilColaborador, curso: CursoCandidato) -> bool:
    """Política de Desenvolvimento: "um colaborador avançado não deve ser direcionado a cursos
    básicos da própria área, exceto os obrigatórios". Vale para qualquer nível já dominado."""
    mesma_area = curso.area.lower() == perfil.area.lower()
    abaixo = NIVEIS.index(curso.nivel) < NIVEIS.index(perfil.nivel)
    return not (mesma_area and abaixo)


def _justificativa_template(perfil: PerfilColaborador, item: CursoRecomendado) -> str:
    fonte = item.fontes[0]
    return (
        f"Curso de nível {ROTULOS_NIVEL[item.curso.nivel]} em {item.curso.area}, indicado para quem está no "
        f"nível {ROTULOS_NIVEL[perfil.nivel]}. Fonte: {fonte.documento}, seção “{fonte.secao}”."
    )


def _cosseno(a: np.ndarray, b: np.ndarray) -> float:
    norma = np.linalg.norm(a) * np.linalg.norm(b)
    return float(a @ b / norma) if norma else 0.0
