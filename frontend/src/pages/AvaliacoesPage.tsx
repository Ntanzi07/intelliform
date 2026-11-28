import { FormEvent, useEffect, useState } from "react";
import { api, Pagina } from "../api";

type Nivel = "BASICO" | "INTERMEDIARIO" | "AVANCADO";
const NIVEIS: Record<Nivel, string> = { BASICO: "Básico", INTERMEDIARIO: "Intermediário", AVANCADO: "Avançado" };
const AREAS = ["Programação", "Dados", "Liderança", "Compliance", "Outra"];

interface Colaborador {
  id: string;
  nome: string;
  cargo: string;
  anosExperiencia: number;
}
interface Avaliacao {
  id: string;
  area: string;
  notaTeorica: number;
  notaPratica: number;
  cursosConcluidos: number;
  autoavaliacao: number;
  nivel: Nivel;
  confianca: number;
  modeloVersao: string;
  criadaEm: string;
}
interface Respostas {
  area: string;
  notaTeorica: number;
  notaPratica: number;
  cursosConcluidos: number;
  autoavaliacao: number;
}

const INICIAL: Respostas = { area: "Programação", notaTeorica: 70, notaPratica: 70, cursosConcluidos: 2, autoavaliacao: 3 };
const pct = (v: number) => `${Math.round(v * 100)}%`;

export default function AvaliacoesPage() {
  const [colaboradores, setColaboradores] = useState<Colaborador[]>([]);
  const [colaboradorId, setColaboradorId] = useState("");
  const [respostas, setRespostas] = useState<Respostas>(INICIAL);
  const [historico, setHistorico] = useState<Avaliacao[]>([]);
  const [resultado, setResultado] = useState<{ avaliacao: Avaliacao; tempoMs: number } | null>(null);
  const [erro, setErro] = useState("");
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    api<Pagina<Colaborador>>("/core/colaboradores?tamanho=100")
      .then((p) => {
        setColaboradores(p.itens);
        if (p.itens.length) setColaboradorId(p.itens[0].id);
      })
      .catch((e) => setErro(e.message));
  }, []);

  useEffect(() => {
    setResultado(null);
    if (!colaboradorId) return;
    api<Avaliacao[]>(`/core/colaboradores/${colaboradorId}/avaliacoes`).then(setHistorico).catch((e) => setErro(e.message));
  }, [colaboradorId]);

  const colaborador = colaboradores.find((c) => c.id === colaboradorId);
  const numero = (campo: keyof Respostas) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setRespostas({ ...respostas, [campo]: Number(e.target.value) });

  async function avaliar(e: FormEvent) {
    e.preventDefault();
    setErro("");
    setEnviando(true);
    const inicio = performance.now();
    try {
      const avaliacao = await api<Avaliacao>(`/core/colaboradores/${colaboradorId}/avaliacoes`, {
        method: "POST",
        body: respostas,
      });
      setResultado({ avaliacao, tempoMs: Math.round(performance.now() - inicio) });
      setHistorico((h) => [avaliacao, ...h]);
    } catch (err) {
      setErro((err as Error).message);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Avaliação de competência</h1>
          <p className="muted">O nível é classificado por um modelo de Machine Learning (RF02).</p>
        </div>
      </div>

      <div className="two-columns">
        <form className="form panel" onSubmit={avaliar}>
          <label>
            Colaborador
            <select value={colaboradorId} onChange={(e) => setColaboradorId(e.target.value)} required>
              {colaboradores.map((c) => (
                <option key={c.id} value={c.id}>{c.nome} — {c.cargo}</option>
              ))}
            </select>
            {colaborador && (
              <small className="muted">
                {colaborador.anosExperiencia} {colaborador.anosExperiencia === 1 ? "ano" : "anos"} de experiência (do cadastro)
              </small>
            )}
          </label>
          <label>
            Área avaliada
            <select value={respostas.area} onChange={(e) => setRespostas({ ...respostas, area: e.target.value })}>
              {AREAS.map((a) => <option key={a}>{a}</option>)}
            </select>
          </label>
          <div className="grid">
            <label>Nota teórica (0–100)<input type="number" min={0} max={100} step="0.1" value={respostas.notaTeorica} onChange={numero("notaTeorica")} required /></label>
            <label>Nota prática (0–100)<input type="number" min={0} max={100} step="0.1" value={respostas.notaPratica} onChange={numero("notaPratica")} required /></label>
            <label>Cursos concluídos<input type="number" min={0} value={respostas.cursosConcluidos} onChange={numero("cursosConcluidos")} required /></label>
          </div>
          <label>
            Autoavaliação: {respostas.autoavaliacao} de 5
            <input type="range" min={1} max={5} value={respostas.autoavaliacao} onChange={numero("autoavaliacao")} />
            <small className="muted">1 = iniciante, 5 = especialista</small>
          </label>
          {erro && <p className="error" role="alert">{erro}</p>}
          <button type="submit" className="primary" disabled={enviando || !colaboradorId}>
            {enviando ? "Classificando..." : "Classificar competência"}
          </button>
        </form>

        <div className="panel result" aria-live="polite">
          {resultado ? (
            <>
              <p className="muted">Nível previsto</p>
              <p className={`nivel nivel-${resultado.avaliacao.nivel}`}>{NIVEIS[resultado.avaliacao.nivel]}</p>
              <p>Confiança do modelo: <strong>{pct(resultado.avaliacao.confianca)}</strong></p>
              <p className="muted small">
                Modelo {resultado.avaliacao.modeloVersao} · respondeu em {resultado.tempoMs} ms
              </p>
            </>
          ) : (
            <p className="muted">Preencha a avaliação e clique em “Classificar competência” para ver o nível previsto.</p>
          )}
        </div>
      </div>

      <h2>Histórico de {colaborador?.nome ?? "colaborador"}</h2>
      {historico.length === 0 ? (
        <p className="empty">Nenhuma avaliação registrada para este colaborador.</p>
      ) : (
        <table className="table">
          <thead>
            <tr><th>Data</th><th>Área</th><th className="num">Teórica</th><th className="num">Prática</th><th>Nível</th><th className="num">Confiança</th></tr>
          </thead>
          <tbody>
            {historico.map((a) => (
              <tr key={a.id}>
                <td>{new Date(a.criadaEm).toLocaleString("pt-BR")}</td>
                <td>{a.area}</td>
                <td className="num">{a.notaTeorica}</td>
                <td className="num">{a.notaPratica}</td>
                <td><span className={`badge nivel-${a.nivel}`}>{NIVEIS[a.nivel]}</span></td>
                <td className="num">{pct(a.confianca)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
