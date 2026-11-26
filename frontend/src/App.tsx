import { Navigate, NavLink, Route, Routes, useLocation, useNavigate } from "react-router-dom";
import { encerrarSessao, getUsuario } from "./api";
import AgentePage from "./pages/AgentePage";
import AvaliacoesPage from "./pages/AvaliacoesPage";
import ColaboradoresPage from "./pages/ColaboradoresPage";
import CursosPage from "./pages/CursosPage";
import LoginPage from "./pages/LoginPage";
import RecomendacoesPage from "./pages/RecomendacoesPage";
import StatusPage from "./pages/StatusPage";
import TreinamentosPage from "./pages/TreinamentosPage";

function Protegida({ children }: { children: React.ReactNode }) {
  return getUsuario() ? <>{children}</> : <Navigate to="/login" replace />;
}

export default function App() {
  useLocation(); // re-renderiza o cabeçalho a cada navegação (login/logout)
  const usuario = getUsuario();
  // RNF03: a tela só mostra o que o papel pode usar (o gateway bloqueia de qualquer forma)
  const gestao = usuario?.papel === "ADMIN" || usuario?.papel === "GESTOR";
  const navigate = useNavigate();

  function sair() {
    encerrarSessao();
    navigate("/login");
  }

  return (
    <div className="layout">
      <header className="topbar">
        <span className="brand">IntelliForm</span>
        {usuario && (
          <>
            <nav>
              {gestao && <NavLink to="/colaboradores">Colaboradores</NavLink>}
              <NavLink to="/cursos">Cursos</NavLink>
              {gestao && <NavLink to="/avaliacoes">Avaliações</NavLink>}
              {gestao && <NavLink to="/recomendacoes">Recomendações</NavLink>}
              {gestao && <NavLink to="/treinamentos">Treinamentos</NavLink>}
              <NavLink to="/agente">Agente</NavLink>
              <NavLink to="/status">Status</NavLink>
            </nav>
            <div className="user">
              <span>
                {usuario.nome} <small>({usuario.papel.toLowerCase()})</small>
              </span>
              <button className="link" onClick={sair}>
                Sair
              </button>
            </div>
          </>
        )}
      </header>
      <main className="content">
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/colaboradores" element={<Protegida><ColaboradoresPage /></Protegida>} />
          <Route path="/cursos" element={<Protegida><CursosPage /></Protegida>} />
          <Route path="/avaliacoes" element={<Protegida><AvaliacoesPage /></Protegida>} />
          <Route path="/recomendacoes" element={<Protegida><RecomendacoesPage /></Protegida>} />
          <Route path="/treinamentos" element={<Protegida><TreinamentosPage /></Protegida>} />
          <Route path="/agente" element={<Protegida><AgentePage /></Protegida>} />
          <Route path="/status" element={<Protegida><StatusPage /></Protegida>} />
          <Route path="*" element={<Navigate to={!usuario ? "/login" : gestao ? "/colaboradores" : "/agente"} replace />} />
        </Routes>
      </main>
    </div>
  );
}
