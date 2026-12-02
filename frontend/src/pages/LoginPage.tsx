import { FormEvent, useState } from "react";
import { useNavigate } from "react-router-dom";
import { api, salvarSessao, Usuario } from "../api";

interface LoginResponse {
  token: string;
  usuario: Usuario;
}

export default function LoginPage() {
  const navigate = useNavigate();
  const [modo, setModo] = useState<"entrar" | "criar">("entrar");
  const [nome, setNome] = useState("");
  const [email, setEmail] = useState("");
  const [senha, setSenha] = useState("");
  const [erro, setErro] = useState("");
  const [enviando, setEnviando] = useState(false);

  async function enviar(e: FormEvent) {
    e.preventDefault();
    setErro("");
    setEnviando(true);
    try {
      if (modo === "criar") {
        await api("/core/auth/registrar", { method: "POST", body: { nome, email, senha } });
      }
      const sessao = await api<LoginResponse>("/core/auth/login", { method: "POST", body: { email, senha } });
      salvarSessao(sessao.token, sessao.usuario);
      navigate(sessao.usuario.papel === "COLABORADOR" ? "/agente" : "/colaboradores", { replace: true });
    } catch (err) {
      setErro((err as Error).message);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <section className="auth-card">
      <h1>{modo === "entrar" ? "Entrar no IntelliForm" : "Criar conta"}</h1>
      <form onSubmit={enviar} className="form">
        {modo === "criar" && (
          <label>
            Nome
            <input value={nome} onChange={(e) => setNome(e.target.value)} required autoComplete="name" />
          </label>
        )}
        <label>
          E-mail
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required autoComplete="email" />
        </label>
        <label>
          Senha
          <input
            type="password"
            value={senha}
            onChange={(e) => setSenha(e.target.value)}
            required
            minLength={modo === "criar" ? 8 : undefined}
            autoComplete={modo === "criar" ? "new-password" : "current-password"}
          />
          {modo === "criar" && <small className="muted">Mínimo de 8 caracteres.</small>}
        </label>
        {erro && <p className="error" role="alert">{erro}</p>}
        <button type="submit" className="primary" disabled={enviando}>
          {enviando ? "Aguarde..." : modo === "entrar" ? "Entrar" : "Criar conta e entrar"}
        </button>
      </form>
      <p className="muted">
        {modo === "entrar" ? "Ainda não tem conta? " : "Já tem conta? "}
        <button className="link" onClick={() => { setModo(modo === "entrar" ? "criar" : "entrar"); setErro(""); }}>
          {modo === "entrar" ? "Criar conta" : "Entrar"}
        </button>
      </p>
    </section>
  );
}
