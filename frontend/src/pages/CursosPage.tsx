import { FormEvent, useCallback, useEffect, useState } from "react";
import { api, getUsuario, Pagina } from "../api";
import { Paginacao } from "./ColaboradoresPage";

type Nivel = "BASICO" | "INTERMEDIARIO" | "AVANCADO";
interface Curso {
  id: string;
  titulo: string;
  descricao: string;
  area: string;
  nivel: Nivel;
  cargaHoras: number;
}
type Dados = Omit<Curso, "id">;

export const NIVEIS: Record<Nivel, string> = { BASICO: "Básico", INTERMEDIARIO: "Intermediário", AVANCADO: "Avançado" };
const VAZIO: Dados = { titulo: "", descricao: "", area: "", nivel: "BASICO", cargaHoras: 8 };

export default function CursosPage() {
  const podeEditar = getUsuario()?.papel !== "COLABORADOR";
  const [busca, setBusca] = useState("");
  const [nivel, setNivel] = useState("");
  const [pagina, setPagina] = useState(0);
  const [resultado, setResultado] = useState<Pagina<Curso> | null>(null);
  const [erro, setErro] = useState("");
  const [editando, setEditando] = useState<{ id?: string; dados: Dados } | null>(null);

  const carregar = useCallback(() => {
    setErro("");
    const params = new URLSearchParams({ pagina: String(pagina), tamanho: "10" });
    if (busca) params.set("busca", busca);
    if (nivel) params.set("nivel", nivel);
    api<Pagina<Curso>>(`/core/cursos?${params}`).then(setResultado).catch((e) => setErro(e.message));
  }, [busca, nivel, pagina]);

  useEffect(() => {
    const t = setTimeout(carregar, 250);
    return () => clearTimeout(t);
  }, [carregar]);

  async function remover(c: Curso) {
    if (!confirm(`Remover o curso "${c.titulo}"? Essa ação não pode ser desfeita.`)) return;
    try {
      await api(`/core/cursos/${c.id}`, { method: "DELETE" });
      carregar();
    } catch (e) {
      setErro((e as Error).message);
    }
  }

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Cursos</h1>
          <p className="muted">{resultado ? `${resultado.total} no catálogo` : "Carregando..."}</p>
        </div>
        {podeEditar && <button className="primary" onClick={() => setEditando({ dados: VAZIO })}>Novo curso</button>}
      </div>

      {editando && (
        <CursoForm inicial={editando} onCancelar={() => setEditando(null)} onSalvo={() => { setEditando(null); carregar(); }} />
      )}

      <div className="filters">
        <input
          className="search"
          placeholder="Buscar por título ou descrição"
          value={busca}
          onChange={(e) => { setBusca(e.target.value); setPagina(0); }}
          aria-label="Buscar cursos"
        />
        <select value={nivel} onChange={(e) => { setNivel(e.target.value); setPagina(0); }} aria-label="Filtrar por nível">
          <option value="">Todos os níveis</option>
          {Object.entries(NIVEIS).map(([v, l]) => <option key={v} value={v}>{l}</option>)}
        </select>
      </div>
      {erro && <p className="error" role="alert">{erro}</p>}

      {resultado && resultado.itens.length === 0 ? (
        <p className="empty">Nenhum curso encontrado com esses filtros.</p>
      ) : (
        <table className="table">
          <thead>
            <tr><th>Título</th><th>Área</th><th>Nível</th><th className="num">Carga</th><th /></tr>
          </thead>
          <tbody>
            {resultado?.itens.map((c) => (
              <tr key={c.id}>
                <td><strong>{c.titulo}</strong><br /><small className="muted">{c.descricao}</small></td>
                <td>{c.area}</td>
                <td>{NIVEIS[c.nivel]}</td>
                <td className="num">{c.cargaHoras} h</td>
                <td className="actions">
                  {podeEditar && (
                    <>
                      <button className="link" onClick={() => setEditando({ id: c.id, dados: { ...c } })}>Editar</button>
                      <button className="link danger" onClick={() => remover(c)}>Remover</button>
                    </>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      <Paginacao pagina={resultado} onMudar={setPagina} />
    </section>
  );
}

function CursoForm({ inicial, onCancelar, onSalvo }: {
  inicial: { id?: string; dados: Dados };
  onCancelar: () => void;
  onSalvo: () => void;
}) {
  const [dados, setDados] = useState<Dados>(inicial.dados);
  const [erro, setErro] = useState("");
  const [salvando, setSalvando] = useState(false);

  async function salvar(e: FormEvent) {
    e.preventDefault();
    setSalvando(true);
    setErro("");
    try {
      await api(inicial.id ? `/core/cursos/${inicial.id}` : "/core/cursos", { method: inicial.id ? "PUT" : "POST", body: dados });
      onSalvo();
    } catch (err) {
      setErro((err as Error).message);
    } finally {
      setSalvando(false);
    }
  }

  return (
    <form className="form panel" onSubmit={salvar}>
      <h2>{inicial.id ? "Editar curso" : "Novo curso"}</h2>
      <div className="grid">
        <label>Título<input value={dados.titulo} onChange={(e) => setDados({ ...dados, titulo: e.target.value })} required /></label>
        <label>Área<input value={dados.area} onChange={(e) => setDados({ ...dados, area: e.target.value })} required placeholder="Ex.: Programação" /></label>
        <label>Nível
          <select value={dados.nivel} onChange={(e) => setDados({ ...dados, nivel: e.target.value as Nivel })}>
            {Object.entries(NIVEIS).map(([v, l]) => <option key={v} value={v}>{l}</option>)}
          </select>
        </label>
        <label>Carga horária (h)<input type="number" min={1} value={dados.cargaHoras} onChange={(e) => setDados({ ...dados, cargaHoras: Number(e.target.value) })} required /></label>
      </div>
      <label>Descrição<textarea rows={3} value={dados.descricao} onChange={(e) => setDados({ ...dados, descricao: e.target.value })} required /></label>
      {erro && <p className="error" role="alert">{erro}</p>}
      <div className="form-actions">
        <button type="submit" className="primary" disabled={salvando}>{salvando ? "Salvando..." : "Salvar curso"}</button>
        <button type="button" onClick={onCancelar}>Cancelar</button>
      </div>
    </form>
  );
}
