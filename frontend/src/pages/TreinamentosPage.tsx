import { FormEvent, useCallback, useEffect, useState } from "react";
import { api, getUsuario } from "../api";

type Status = "PENDENTE" | "EM_ANDAMENTO" | "CONCLUIDO" | "FALHOU";
const ROTULOS: Record<Status, string> = {
  PENDENTE: "Na fila",
  EM_ANDAMENTO: "Em andamento",
  CONCLUIDO: "Concluído",
  FALHOU: "Falhou",
};
const ATUALIZACAO_MS = 3000;

interface Evento {
  status: Status;
  progresso: number;
  mensagem: string;
  ocorridoEm: string;
}
interface Treinamento {
  id: string;
  descricao: string;
  quantidadeAmostras: number;
  solicitadoPor: string;
  status: Status;
  progresso: number;
  mensagem: string;
  modeloVersao: string | null;
  acuracia: number | null;
  f1Macro: number | null;
  naFila: boolean;
  criadaEm: string;
  eventos: Evento[] | null;
}

const emAberto = (t: Treinamento) => t.status === "PENDENTE" || t.status === "EM_ANDAMENTO";
const hora = (iso: string) => new Date(iso).toLocaleTimeString("pt-BR");

export default function TreinamentosPage() {
  const [lista, setLista] = useState<Treinamento[] | null>(null);
  const [selecionado, setSelecionado] = useState<Treinamento | null>(null);
  const [erro, setErro] = useState("");

  const carregar = useCallback(async () => {
    try {
      setLista(await api<Treinamento[]>("/core/treinamentos"));
      setErro("");
    } catch (e) {
      setErro((e as Error).message);
    }
  }, []);

  const abrir = useCallback(async (id: string) => {
    try {
      setSelecionado(await api<Treinamento>(`/core/treinamentos/${id}`));
    } catch (e) {
      setErro((e as Error).message);
    }
  }, []);

  useEffect(() => {
    carregar();
  }, [carregar]);

  // Atualiza sozinho enquanto houver treinamento na fila ou rodando (RF05).
  const temAberto = (lista ?? []).some(emAberto);
  useEffect(() => {
    if (!temAberto) return;
    const t = setInterval(() => {
      carregar();
      if (selecionado) abrir(selecionado.id);
    }, ATUALIZACAO_MS);
    return () => clearInterval(t);
  }, [temAberto, carregar, abrir, selecionado]);

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Treinamento de modelos</h1>
          <p className="muted">
            Os pedidos entram numa fila e são processados pelo serviço de ML em segundo plano.
            {temAberto && " Atualizando automaticamente..."}
          </p>
        </div>
      </div>

      <NovaSolicitacao onCriada={(t) => { carregar(); abrir(t.id); }} />
      {erro && <p className="error" role="alert">{erro}</p>}

      <div className="two-columns">
        <div>
          {lista && lista.length === 0 ? (
            <p className="empty">Nenhum treinamento solicitado ainda.</p>
          ) : (
            <table className="table selectable">
              <thead>
                <tr><th>Solicitação</th><th>Status</th><th>Progresso</th></tr>
              </thead>
              <tbody>
                {lista?.map((t) => (
                  <tr
                    key={t.id}
                    className={selecionado?.id === t.id ? "selected" : ""}
                    onClick={() => abrir(t.id)}
                    tabIndex={0}
                    onKeyDown={(e) => e.key === "Enter" && abrir(t.id)}
                  >
                    <td>
                      <strong>{t.descricao}</strong>
                      <br />
                      <small className="muted">
                        {t.quantidadeAmostras.toLocaleString("pt-BR")} amostras · {t.solicitadoPor} · {hora(t.criadaEm)}
                      </small>
                    </td>
                    <td><span className={`badge status-${t.status}`}>{ROTULOS[t.status]}</span></td>
                    <td className="progress-cell">
                      <div className="progress" role="progressbar" aria-valuenow={t.progresso} aria-valuemin={0} aria-valuemax={100}>
                        <div style={{ width: `${t.progresso}%` }} />
                      </div>
                      <small>{t.progresso}%</small>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>

        <aside className="panel" aria-live="polite">
          {selecionado ? <Detalhe t={selecionado} /> : <p className="muted">Selecione um treinamento para ver o andamento.</p>}
        </aside>
      </div>
    </section>
  );
}

function NovaSolicitacao({ onCriada }: { onCriada: (t: Treinamento) => void }) {
  const [descricao, setDescricao] = useState("");
  const [amostras, setAmostras] = useState(3000);
  const [enviando, setEnviando] = useState(false);
  const [erro, setErro] = useState("");
  const [aviso, setAviso] = useState("");

  async function enviar(e: FormEvent) {
    e.preventDefault();
    setEnviando(true);
    setErro("");
    setAviso("");
    try {
      const criado = await api<Treinamento>("/core/treinamentos", {
        method: "POST",
        body: { descricao, quantidadeAmostras: amostras, solicitadoPor: getUsuario()?.nome ?? "Usuário" },
      });
      setDescricao("");
      setAviso(
        criado.naFila
          ? "Solicitação aceita e enviada para a fila."
          : "Solicitação aceita. A fila está indisponível no momento; ela será enviada automaticamente.",
      );
      onCriada(criado);
    } catch (err) {
      setErro((err as Error).message);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <form className="form panel inline-form" onSubmit={enviar}>
      <label className="grow">
        Descrição
        <input value={descricao} onChange={(e) => setDescricao(e.target.value)} required maxLength={300}
          placeholder="Ex.: Retreino com avaliações do trimestre" />
      </label>
      <label>
        Amostras
        <input type="number" min={500} max={50000} step={500} value={amostras}
          onChange={(e) => setAmostras(Number(e.target.value))} required />
      </label>
      <button type="submit" className="primary" disabled={enviando}>
        {enviando ? "Enviando..." : "Solicitar treinamento"}
      </button>
      {erro && <p className="error full" role="alert">{erro}</p>}
      {aviso && <p className="success full" role="status">{aviso}</p>}
    </form>
  );
}

function Detalhe({ t }: { t: Treinamento }) {
  return (
    <>
      <h2>{t.descricao}</h2>
      <p><span className={`badge status-${t.status}`}>{ROTULOS[t.status]}</span> {t.mensagem}</p>
      {t.status === "PENDENTE" && !t.naFila && (
        <p className="muted small">Ainda não chegou à fila (RabbitMQ fora do ar). Reenvio automático em andamento.</p>
      )}
      {t.status === "CONCLUIDO" && t.acuracia != null && (
        <dl className="metrics">
          <div><dt>Modelo</dt><dd>{t.modeloVersao}</dd></div>
          <div><dt>Acurácia</dt><dd>{(t.acuracia * 100).toFixed(1)}%</dd></div>
          <div><dt>F1 macro</dt><dd>{t.f1Macro?.toFixed(3)}</dd></div>
        </dl>
      )}
      <ol className="timeline">
        {t.eventos?.map((e, i) => (
          <li key={i} className={`status-${e.status}`}>
            <span className="time">{hora(e.ocorridoEm)}</span>
            <span>{e.mensagem} <small className="muted">({e.progresso}%)</small></span>
          </li>
        ))}
      </ol>
    </>
  );
}
