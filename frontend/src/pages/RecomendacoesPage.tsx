import { useEffect, useState } from "react";
import { api, Pagina } from "../api";

type Nivel = "BASICO" | "INTERMEDIARIO" | "AVANCADO";
const NIVEIS: Record<Nivel, string> = { BASICO: "Básico", INTERMEDIARIO: "Intermediário", AVANCADO: "Avançado" };
const CIRCUITO: Record<string, string> = {
  CLOSED: "IA disponível",
  OPEN: "IA pausada após falhas",
  HALF_OPEN: "IA em teste de retorno",
};

interface Colaborador {
  id: string;
  nome: string;
  cargo: string;
}
interface Item {
  cursoId: string;
  titulo: string;
  area: string;
  nivel: Nivel;
  cargaHoras: number;
  justificativa: string;
  fontes: { documento: string; secao: string }[];
}
interface Recomendacao {
  nivelConsiderado: Nivel;
  areaConsiderada: string;
  origem: "IA_RAG" | "REGRA_BASICA";
  aviso: string | null;
  itens: Item[];
}

export default function RecomendacoesPage() {
  const [colaboradores, setColaboradores] = useState<Colaborador[]>([]);
  const [colaboradorId, setColaboradorId] = useState("");
  const [resultado, setResultado] = useState<{ rec: Recomendacao; segundos: number } | null>(null);
  const [circuito, setCircuito] = useState<string>("");
  const [carregando, setCarregando] = useState(false);
  const [erro, setErro] = useState("");

  const atualizarCircuito = () =>
    api<{ circuito: string }>("/core/recomendacoes/ia").then((e) => setCircuito(e.circuito)).catch(() => setCircuito(""));

  useEffect(() => {
    api<Pagina<Colaborador>>("/core/colaboradores?tamanho=100")
      .then((p) => {
        setColaboradores(p.itens);
        if (p.itens.length) setColaboradorId(p.itens[0].id);
      })
      .catch((e) => setErro(e.message));
    atualizarCircuito();
  }, []);

  async function gerar() {
    setErro("");
    setResultado(null);
    setCarregando(true);
    const inicio = performance.now();
    try {
      const rec = await api<Recomendacao>(`/core/colaboradores/${colaboradorId}/recomendacoes`);
      setResultado({ rec, segundos: Math.round((performance.now() - inicio) / 100) / 10 });
    } catch (e) {
      setErro((e as Error).message);
    } finally {
      setCarregando(false);
      atualizarCircuito();
    }
  }

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Recomendação de cursos</h1>
          <p className="muted">
            A IA consulta os documentos institucionais (RAG) e indica cursos do catálogo para o colaborador.
          </p>
        </div>
        {circuito && <span className={`badge circuito-${circuito}`} title="Estado do circuit breaker">{CIRCUITO[circuito] ?? circuito}</span>}
      </div>

      <div className="form panel inline-form">
        <label className="grow">
          Colaborador
          <select value={colaboradorId} onChange={(e) => { setColaboradorId(e.target.value); setResultado(null); }}>
            {colaboradores.map((c) => <option key={c.id} value={c.id}>{c.nome} — {c.cargo}</option>)}
          </select>
        </label>
        <button className="primary" onClick={gerar} disabled={carregando || !colaboradorId}>
          {carregando ? "Consultando documentos..." : "Gerar recomendações"}
        </button>
        {carregando && (
          <p className="muted full" role="status">
            O modelo de linguagem roda localmente em CPU; a resposta pode levar alguns segundos.
          </p>
        )}
      </div>

      {erro && <p className="error" role="alert">{erro}</p>}

      {resultado && (
        <>
          <div className="rec-summary">
            <span className={`badge origem-${resultado.rec.origem}`}>
              {resultado.rec.origem === "IA_RAG" ? "Gerado por IA com documentos institucionais" : "Recomendação básica (sem IA)"}
            </span>
            <span className="muted small">
              Considerando nível {NIVEIS[resultado.rec.nivelConsiderado].toLowerCase()} em {resultado.rec.areaConsiderada} ·{" "}
              {resultado.segundos} s
            </span>
          </div>
          {resultado.rec.aviso && <p className="warning" role="status">{resultado.rec.aviso}</p>}
          {resultado.rec.itens.length === 0 ? (
            <p className="empty">Nenhum curso do catálogo se encaixa neste perfil agora.</p>
          ) : (
            <div className="cards">
              {resultado.rec.itens.map((item) => (
                <article key={item.cursoId} className="panel card">
                  <h2>{item.titulo}</h2>
                  <p className="muted small">{item.area} · {NIVEIS[item.nivel]} · {item.cargaHoras} h</p>
                  <p>{item.justificativa}</p>
                  {item.fontes.length > 0 && (
                    <p className="muted small fonte">
                      Fonte: {item.fontes.map((f) => `${f.documento} — ${f.secao}`).join("; ")}
                    </p>
                  )}
                </article>
              ))}
            </div>
          )}
        </>
      )}
    </section>
  );
}
