import { NavLink, Route, Routes } from "react-router-dom";
import StatusPage from "./pages/StatusPage";

export default function App() {
  return (
    <div className="layout">
      <header className="topbar">
        <span className="brand">IntelliForm</span>
        <nav>
          <NavLink to="/" end>
            Status
          </NavLink>
        </nav>
      </header>
      <main className="content">
        <Routes>
          <Route path="/" element={<StatusPage />} />
        </Routes>
      </main>
    </div>
  );
}
