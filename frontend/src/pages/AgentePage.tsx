import { FormEvent, useCallback, useEffect, useRef, useState } from "react";
import { api, getUsuario } from "../api";

interface FerramentaUsada {
  nome: string;
  argumentos: string;
  permitida: boolean;
}
interface Proposta {
  id: string;
  tipo: "AGENDAR_ACOMPANHAMENTO" | "SOLICITAR_RETREINO_MODELO";
  resumo: string;
  status: "PENDENTE" | "EXECUTADA" | "REJEITADA" | "FALHOU";
  solicitanteNome: string;
  resultado: string | null;
}
interface Acompanhamento {
  id: string;
  colaboradorNome: string;
  data: string;
  objetivo: string;
  agendadoPor: string;
}
interface Mensagem {
  autor: "usuario" | "agente";
  texto: string;
  ferramentas?: FerramentaUsada[];
  propostas?: Proposta[];
}
interface ConversaResponse {
  resposta: string;
  ferramentasUsadas: FerramentaUsada[];
  propostas: Proposta[];
  ferramentasDisponiveis: string[];
}

const SUGESTOES: Record<string, string[]> = {
  COLABORADOR: ["Quais cursos de Dados existem?", "Me mostre os dados da Ana Souza"],
  GESTOR: [
    "Quem é a Ana Souza?",
    "Que cursos você recomenda para o Bruno Lima?",
    "Agende um acompanhamento com a Carla Mendes na próxima segunda para revisar o PDI",
  ],
  ADMIN: [
    "Como estão os treinamentos do modelo?",
    "Proponha um retreino do modelo com 5000 amostras para incluir as avaliações do trimestre",
    "Agende um acompanhamento com o Diego Rocha em 2026-12-15 sobre liderança",
  ],
};
const ROTULO_STATUS: Record<Proposta["status"], string> = {
  PENDENTE: "Aguardando sua aprovação",
  EXECUTADA: "Aprovada e executada",
  REJEITADA: "Rejeitada",
  FALHOU: "Falhou ao executar",
};

export default function AgentePage() {
  const usuario = getUsuario();
  const gestao = usuario?.papel === "ADMIN" || usuario?.papel === "GESTOR";
  const [mensagens, setMensagens] = useState<Mensagem[]>([]);
  const [texto, setTexto] = useState("");
  const [pensando, setPensando] = useState(false);
  const [erro, setErro] = useState("");
  const [pendentes, setPendentes] = useState<Proposta[]>([]);
  const [agendados, setAgendados] = useState<Acompanhamento[]>([]);
  const fim = useRef<HTMLDivElement>(null);

  const carregarPainel = useCallback(() => {
    if (!gestao) return;
    api<Proposta[]>("/agents/propostas?status=PENDENTE").then(setPendentes).catch(() => undefined);
    api<Acompanhamento[]>("/agents/acompanhamentos").then(setAgendados).catch(() => undefined);
  }, [gestao]);

  useEffect(() => {
    carregarPainel();
  }, [carregarPainel]);
  // Chaves de propósito: no Chromium recente scrollIntoView devolve uma Promise, e o React
  // tentaria chamá-la como função de limpeza do efeito (tela em branco).
  useEffect(() => {
    fim.current?.scrollIntoView({ behavior: "smooth", block: "end" });
  }, [mensagens, pensando]);

  async function enviar(mensagem: string) {
    if (!mensagem.trim() || pensando) return;
    setErro("");
    const historico = mensagens.map((m) => ({ autor: m.autor, texto: m.texto }));
    setMensagens((m) => [...m, { autor: "usuario", texto: mensagem }]);
    setTexto("");
    setPensando(true);
    try {
      const r = await api<ConversaResponse>("/agents/agente/conversar", { method: "POST", body: { mensagem, historico } });
      setMensagens((m) => [...m, { autor: "agente", texto: r.resposta, ferramentas: r.ferramentasUsadas, propostas: r.propostas }]);
      if (r.propostas.length) carregarPainel();
    } catch (e) {
      setErro((e as Error).message);
    } finally {
      setPensando(false);
    }
  }

  async function decidir(proposta: Proposta, acao: "aprovar" | "rejeitar") {
    try {
      const atualizada = await api<Proposta>(`/agents/propostas/${proposta.id}/${acao}`, { method: "POST" });
      setMensagens((ms) => ms.map((m) => ({ ...m, propostas: m.propostas?.map((p) => (p.id === atualizada.id ? atualizada : p)) })));
      carregarPainel();
    } catch (e) {
      setErro((e as Error).message);
    }
  }

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Agente de orientação</h1>
          <p className="muted">
            O agente consulta o sistema com ferramentas. Ações como agendar ou retreinar viram propostas que só
            acontecem com a sua aprovação.
          </p>
        </div>
      </div>

      <div className={gestao ? "two-columns" : ""}>
        <div className="panel chat">
          <div className="chat-mensagens" aria-live="polite">
            {mensagens.length === 0 && (
              <div className="chat-vazio">
                <p className="muted">Experimente perguntar:</p>
                {(SUGESTOES[usuario?.papel ?? "COLABORADOR"] ?? []).map((s) => (
                  <button key={s} className="sugestao" onClick={() => enviar(s)}>{s}</button>
                ))}
              </div>
            )}
            {mensagens.map((m, i) => (
              <div key={i} className={`balao ${m.autor}`}>
                <p>{m.texto}</p>
                {m.ferramentas && m.ferramentas.length > 0 && (
                  <div className="ferramentas">
                    {m.ferramentas.map((f, j) => (
                      <span key={j} className={`chip ${f.permitida ? "" : "negada"}`} title={f.argumentos}>
                        {f.permitida ? "🔧" : "⛔"} {f.nome}
                      </span>
                    ))}
                  </div>
                )}
                {m.propostas?.map((p) => (
                  <PropostaCard key={p.id} p={p} onDecidir={decidir} />
                ))}
              </div>
            ))}
            {pensando && <div className="balao agente"><p className="muted">Pensando e consultando o sistema…</p></div>}
            <div ref={fim} />
          </div>
          {erro && <p className="error" role="alert">{erro}</p>}
          <form className="chat-entrada" onSubmit={(e: FormEvent) => { e.preventDefault(); enviar(texto); }}>
            <input value={texto} onChange={(e) => setTexto(e.target.value)} maxLength={1000}
              placeholder="Escreva sua pergunta ao agente" aria-label="Mensagem para o agente" disabled={pensando} />
            <button type="submit" className="primary" disabled={pensando || !texto.trim()}>Enviar</button>
          </form>
        </div>

        {gestao && (
          <aside>
            <div className="panel">
              <h2>Propostas pendentes</h2>
              {pendentes.length === 0 ? <p className="muted small">Nada aguardando aprovação.</p>
                : pendentes.map((p) => <PropostaCard key={p.id} p={p} onDecidir={decidir} />)}
            </div>
            <div className="panel">
              <h2>Acompanhamentos agendados</h2>
              {agendados.length === 0 ? <p className="muted small">Nenhum acompanhamento agendado.</p> : (
                <ul className="lista-simples">
                  {agendados.map((a) => (
                    <li key={a.id}>
                      <strong>{new Date(a.data + "T12:00:00").toLocaleDateString("pt-BR")}</strong> · {a.colaboradorNome}
                      <br /><small className="muted">{a.objetivo} — por {a.agendadoPor}</small>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </aside>
        )}
      </div>
    </section>
  );
}

function PropostaCard({ p, onDecidir }: { p: Proposta; onDecidir: (p: Proposta, a: "aprovar" | "rejeitar") => void }) {
  return (
    <div className={`proposta status-${p.status}`}>
      <p className="small"><strong>Proposta do agente:</strong> {p.resumo}</p>
      {p.status === "PENDENTE" ? (
        <div className="form-actions">
          <button className="primary" onClick={() => onDecidir(p, "aprovar")}>Aprovar e executar</button>
          <button onClick={() => onDecidir(p, "rejeitar")}>Rejeitar</button>
        </div>
      ) : (
        <p className="small muted">{ROTULO_STATUS[p.status]}{p.resultado ? ` — ${p.resultado}` : ""}</p>
      )}
    </div>
  );
}
