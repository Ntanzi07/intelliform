import { useEffect, useState } from "react";
import { apiGet } from "../api";

type ServiceState = "verificando" | "no ar" | "fora do ar";

const SERVICES = [
  { id: "core", name: "Core (negócio)", path: "/core/info" },
  { id: "agents", name: "Agentes de IA", path: "/agents/info" },
  { id: "ml", name: "Machine Learning", path: "/ml/info" },
  { id: "rag", name: "RAG", path: "/rag/info" },
];

export default function StatusPage() {
  const [states, setStates] = useState<Record<string, ServiceState>>(
    Object.fromEntries(SERVICES.map((s) => [s.id, "verificando" as ServiceState])),
  );

  useEffect(() => {
    SERVICES.forEach((service) => {
      apiGet(service.path)
        .then(() => setStates((prev) => ({ ...prev, [service.id]: "no ar" })))
        .catch(() => setStates((prev) => ({ ...prev, [service.id]: "fora do ar" })));
    });
  }, []);

  return (
    <section>
      <h1>Status dos serviços</h1>
      <p className="muted">Cada serviço é consultado pelo gateway.</p>
      <ul className="status-list">
        {SERVICES.map((service) => (
          <li key={service.id}>
            <span>{service.name}</span>
            <span className={`badge badge-${states[service.id].replace(/ /g, "-")}`}>
              {states[service.id]}
            </span>
          </li>
        ))}
      </ul>
    </section>
  );
}
