"""Domínio do RAG: entidades e regras puras, sem banco, sem Ollama, sem FastAPI."""
import hashlib
import re
from dataclasses import dataclass, field

NIVEIS = ("BASICO", "INTERMEDIARIO", "AVANCADO")
ROTULOS_NIVEL = {"BASICO": "básico", "INTERMEDIARIO": "intermediário", "AVANCADO": "avançado"}


class ServicoDeIAIndisponivel(RuntimeError):
    """Ollama ou banco vetorial fora do ar (vira HTTP 503)."""


@dataclass(frozen=True)
class Trecho:
    """Pedaço de um documento institucional, a unidade que é indexada e recuperada."""

    documento: str
    secao: str
    conteudo: str

    @property
    def hash(self) -> str:
        return hashlib.sha256(f"{self.documento}|{self.secao}|{self.conteudo}".encode()).hexdigest()

    @property
    def texto_para_embedding(self) -> str:
        return f"{self.documento} - {self.secao}: {self.conteudo}"


@dataclass(frozen=True)
class TrechoRecuperado:
    trecho: Trecho
    similaridade: float


@dataclass(frozen=True)
class PerfilColaborador:
    """Só o necessário para recomendar. Sem nome nem e-mail: dados pessoais não vão para o LLM."""

    cargo: str
    departamento: str
    anos_experiencia: int
    nivel: str
    area: str

    def __post_init__(self) -> None:
        if self.nivel not in NIVEIS:
            raise ValueError(f"Nível inválido: {self.nivel}")

    def como_pergunta(self) -> str:
        return (
            f"Quais cursos e trilhas a empresa recomenda para um {self.cargo} do departamento "
            f"{self.departamento}, com {self.anos_experiencia} anos de experiência, classificado no nível "
            f"{ROTULOS_NIVEL[self.nivel]} na área de {self.area}?"
        )


@dataclass(frozen=True)
class CursoCandidato:
    id: str
    titulo: str
    descricao: str
    area: str
    nivel: str

    @property
    def texto(self) -> str:
        return f"{self.titulo} ({self.area}, nível {ROTULOS_NIVEL[self.nivel]}): {self.descricao}"


@dataclass(frozen=True)
class Fonte:
    documento: str
    secao: str
    trecho: str


@dataclass
class CursoRecomendado:
    curso: CursoCandidato
    pontuacao: float
    fontes: list[Fonte] = field(default_factory=list)
    justificativa: str = ""


@dataclass
class Recomendacao:
    itens: list[CursoRecomendado]
    gerado_por: str  # "llm" ou "template" (LLM indisponível, justificativa montada pelas fontes)
    trechos_usados: int


def dividir_markdown(documento: str, texto: str, max_caracteres: int = 800) -> list[Trecho]:
    """Divide um documento markdown em trechos por seção (##). Seções longas viram vários trechos."""
    titulo = documento
    secao_atual = "Introdução"
    buffer: list[str] = []
    trechos: list[Trecho] = []

    def fechar() -> None:
        conteudo = " ".join(" ".join(buffer).split())
        if not conteudo:
            return
        for parte in _quebrar(conteudo, max_caracteres):
            trechos.append(Trecho(titulo, secao_atual, parte))

    for linha in texto.splitlines():
        if linha.startswith("# "):
            titulo = linha[2:].strip()
        elif linha.startswith("## "):
            fechar()
            buffer = []
            secao_atual = linha[3:].strip()
        else:
            buffer.append(linha)
    fechar()
    return trechos


def _quebrar(texto: str, limite: int) -> list[str]:
    if len(texto) <= limite:
        return [texto]
    frases = re.split(r"(?<=[.!?])\s+", texto)
    partes, atual = [], ""
    for frase in frases:
        if atual and len(atual) + len(frase) + 1 > limite:
            partes.append(atual)
            atual = frase
        else:
            atual = f"{atual} {frase}".strip()
    if atual:
        partes.append(atual)
    return partes
