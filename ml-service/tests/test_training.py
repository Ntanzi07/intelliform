import json
from uuid import uuid4

import pytest

from app.training.domain import EventoStatus, SolicitacaoInvalida, SolicitacaoTreinamento, StatusTreinamento
from app.training.service import ExecutarTreinamento


class PublicadorFalso:
    def __init__(self):
        self.eventos: list[EventoStatus] = []

    def publicar(self, evento):
        self.eventos.append(evento)


def treinador_falso(quantidade, versao):
    return {"versao": versao, "acuracia": 0.83, "f1_macro": 0.81}


def solicitacao(amostras=1000):
    return SolicitacaoTreinamento(uuid4(), "Retreino trimestral", amostras)


def test_publica_etapas_em_ordem_e_conclui_com_metricas():
    publicador = PublicadorFalso()
    final = ExecutarTreinamento(publicador, treinador_falso, dormir=lambda _: None).executar(solicitacao())

    status = [e.status for e in publicador.eventos]
    progresso = [e.progresso for e in publicador.eventos]
    assert status[:-1] == [StatusTreinamento.EM_ANDAMENTO] * 4
    assert progresso == sorted(progresso), "o progresso nunca pode voltar"
    assert final.status == StatusTreinamento.CONCLUIDO
    assert final.progresso == 100
    assert final.acuracia == 0.83
    assert final.modelo_versao.startswith("v-")


def test_erro_no_treino_vira_status_falhou():
    def treinador_quebrado(quantidade, versao):
        raise RuntimeError("memória insuficiente")

    publicador = PublicadorFalso()
    final = ExecutarTreinamento(publicador, treinador_quebrado, dormir=lambda _: None).executar(solicitacao())

    assert final.status == StatusTreinamento.FALHOU
    assert "memória insuficiente" in final.mensagem
    assert publicador.eventos[-1] is final


def test_mensagem_da_fila_e_convertida_no_dominio():
    sid = uuid4()
    s = SolicitacaoTreinamento.de_mensagem({"solicitacaoId": str(sid), "descricao": "x", "quantidadeAmostras": 2000})
    assert s.solicitacao_id == sid
    assert s.quantidade_amostras == 2000


@pytest.mark.parametrize("dados", [
    {"descricao": "sem id", "quantidadeAmostras": 1000},
    {"solicitacaoId": "nao-e-uuid", "quantidadeAmostras": 1000},
    {"solicitacaoId": str(uuid4()), "quantidadeAmostras": 10},
])
def test_mensagem_invalida_e_rejeitada(dados):
    with pytest.raises(SolicitacaoInvalida):
        SolicitacaoTreinamento.de_mensagem(dados)


def test_evento_usa_o_contrato_em_camel_case_do_core():
    evento = EventoStatus(uuid4(), StatusTreinamento.CONCLUIDO, 100, "ok", "v-1", 0.8, 0.7)
    mensagem = json.loads(json.dumps(evento.para_mensagem()))
    assert set(mensagem) == {"solicitacaoId", "status", "progresso", "mensagem", "modeloVersao", "acuracia", "f1Macro"}
    assert mensagem["status"] == "CONCLUIDO"


def test_treinador_real_salva_modelo_versionado(tmp_path):
    from app.classification import train

    metadados = train.treinar(tmp_path / "v-teste", quantidade=600, versao="v-teste")
    assert (tmp_path / "v-teste" / train.ARQUIVO_MODELO).exists()
    assert metadados["versao"] == "v-teste"
    assert metadados["amostras_treino"] == 480
