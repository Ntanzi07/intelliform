import { Navigate, NavLink, Route, Routes, useLocation, useNavigate } from "react-router-dom";
import { encerrarSessao, getUsuario } from "./api";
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
              <NavLink to="/colaboradores">Colaboradores</NavLink>
              <NavLink to="/cursos">Cursos</NavLink>
              <NavLink to="/avaliacoes">Avaliações</NavLink>
              <NavLink to="/recomendacoes">Recomendações</NavLink>
              <NavLink to="/treinamentos">Treinamentos</NavLink>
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
          <Route path="/status" element={<Protegida><StatusPage /></Protegida>} />
          <Route path="*" element={<Navigate to={usuario ? "/colaboradores" : "/login"} replace />} />
        </Routes>
      </main>
    </div>
  );
}
