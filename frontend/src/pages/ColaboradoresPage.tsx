import { FormEvent, useCallback, useEffect, useState } from "react";
import { api, Pagina } from "../api";

interface Colaborador {
  id: string;
  nome: string;
  email: string;
  cargo: string;
  departamento: string;
  anosExperiencia: number;
}
type Dados = Omit<Colaborador, "id">;

const VAZIO: Dados = { nome: "", email: "", cargo: "", departamento: "", anosExperiencia: 0 };

export default function ColaboradoresPage() {
  const [busca, setBusca] = useState("");
  const [pagina, setPagina] = useState(0);
  const [resultado, setResultado] = useState<Pagina<Colaborador> | null>(null);
  const [erro, setErro] = useState("");
  const [editando, setEditando] = useState<{ id?: string; dados: Dados } | null>(null);

  const carregar = useCallback(() => {
    setErro("");
    api<Pagina<Colaborador>>(`/core/colaboradores?busca=${encodeURIComponent(busca)}&pagina=${pagina}&tamanho=10`)
      .then(setResultado)
      .catch((e) => setErro(e.message));
  }, [busca, pagina]);

  useEffect(() => {
    const t = setTimeout(carregar, 250);
    return () => clearTimeout(t);
  }, [carregar]);

  async function remover(c: Colaborador) {
    if (!confirm(`Remover ${c.nome}? Essa ação não pode ser desfeita.`)) return;
    try {
      await api(`/core/colaboradores/${c.id}`, { method: "DELETE" });
      carregar();
    } catch (e) {
      setErro((e as Error).message);
    }
  }

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Colaboradores</h1>
          <p className="muted">{resultado ? `${resultado.total} cadastrados` : "Carregando..."}</p>
        </div>
        <button className="primary" onClick={() => setEditando({ dados: VAZIO })}>
          Novo colaborador
        </button>
      </div>

      {editando && (
        <ColaboradorForm
          inicial={editando}
          onCancelar={() => setEditando(null)}
          onSalvo={() => { setEditando(null); carregar(); }}
        />
      )}

      <input
        className="search"
        placeholder="Buscar por nome ou e-mail"
        value={busca}
        onChange={(e) => { setBusca(e.target.value); setPagina(0); }}
        aria-label="Buscar colaboradores"
      />
      {erro && <p className="error" role="alert">{erro}</p>}

      {resultado && resultado.itens.length === 0 ? (
        <p className="empty">{busca ? `Nenhum colaborador encontrado para "${busca}".` : "Nenhum colaborador cadastrado ainda."}</p>
      ) : (
        <table className="table">
          <thead>
            <tr>
              <th>Nome</th><th>E-mail</th><th>Cargo</th><th>Departamento</th><th className="num">Experiência</th><th />
            </tr>
          </thead>
          <tbody>
            {resultado?.itens.map((c) => (
              <tr key={c.id}>
                <td>{c.nome}</td>
                <td>{c.email}</td>
                <td>{c.cargo}</td>
                <td>{c.departamento}</td>
                <td className="num">{c.anosExperiencia} {c.anosExperiencia === 1 ? "ano" : "anos"}</td>
                <td className="actions">
                  <button className="link" onClick={() => setEditando({ id: c.id, dados: { ...c } })}>Editar</button>
                  <button className="link danger" onClick={() => remover(c)}>Remover</button>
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

function ColaboradorForm({ inicial, onCancelar, onSalvo }: {
  inicial: { id?: string; dados: Dados };
  onCancelar: () => void;
  onSalvo: () => void;
}) {
  const [dados, setDados] = useState<Dados>(inicial.dados);
  const [erro, setErro] = useState("");
  const [salvando, setSalvando] = useState(false);
  const campo = (nome: keyof Dados) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setDados({ ...dados, [nome]: nome === "anosExperiencia" ? Number(e.target.value) : e.target.value });

  async function salvar(e: FormEvent) {
    e.preventDefault();
    setSalvando(true);
    setErro("");
    try {
      await api(inicial.id ? `/core/colaboradores/${inicial.id}` : "/core/colaboradores", {
        method: inicial.id ? "PUT" : "POST",
        body: dados,
      });
      onSalvo();
    } catch (err) {
      setErro((err as Error).message);
    } finally {
      setSalvando(false);
    }
  }

  return (
    <form className="form panel" onSubmit={salvar}>
      <h2>{inicial.id ? "Editar colaborador" : "Novo colaborador"}</h2>
      <div className="grid">
        <label>Nome<input value={dados.nome} onChange={campo("nome")} required /></label>
        <label>E-mail<input type="email" value={dados.email} onChange={campo("email")} required /></label>
        <label>Cargo<input value={dados.cargo} onChange={campo("cargo")} required /></label>
        <label>Departamento<input value={dados.departamento} onChange={campo("departamento")} required /></label>
        <label>Anos de experiência<input type="number" min={0} value={dados.anosExperiencia} onChange={campo("anosExperiencia")} required /></label>
      </div>
      {erro && <p className="error" role="alert">{erro}</p>}
      <div className="form-actions">
        <button type="submit" className="primary" disabled={salvando}>{salvando ? "Salvando..." : "Salvar colaborador"}</button>
        <button type="button" onClick={onCancelar}>Cancelar</button>
      </div>
    </form>
  );
}

export function Paginacao<T>({ pagina, onMudar }: { pagina: Pagina<T> | null; onMudar: (p: number) => void }) {
  if (!pagina || pagina.totalPaginas <= 1) return null;
  return (
    <div className="pagination">
      <button disabled={pagina.pagina === 0} onClick={() => onMudar(pagina.pagina - 1)}>Anterior</button>
      <span>Página {pagina.pagina + 1} de {pagina.totalPaginas}</span>
      <button disabled={pagina.pagina + 1 >= pagina.totalPaginas} onClick={() => onMudar(pagina.pagina + 1)}>Próxima</button>
    </div>
  );
}
