// RNF01: 95% das consultas de classificação em até 2 s, com 300 usuários simultâneos.
//
// Rodar (com a aplicação no ar):
//   docker compose --profile load-test run --rm k6
//
// Cada usuário virtual (VU) faz uma classificação, "pensa" por 0,5 a 1,5 s e repete,
// como alguém preenchendo avaliações. A carga sobe até 300 VUs, fica 1 minuto e desce.
import http from "k6/http";
import { check, sleep } from "k6";

const BASE_URL = __ENV.BASE_URL || "http://localhost:8080";
const AREAS = ["Programação", "Dados", "Liderança", "Compliance", "Outra"];

export const options = {
  scenarios: {
    usuarios_simultaneos: {
      executor: "ramping-vus",
      startVUs: 0,
      stages: [
        { duration: "20s", target: 300 }, // sobe até 300 usuários
        { duration: "60s", target: 300 }, // mantém 300 usuários
        { duration: "10s", target: 0 },   // desce
      ],
    },
  },
  thresholds: {
    // O critério do RNF01. Se falhar, o k6 termina com código de erro.
    "http_req_duration{endpoint:classify}": ["p(95)<2000"],
    "http_req_failed{endpoint:classify}": ["rate<0.01"],
    checks: ["rate>0.99"],
  },
  summaryTrendStats: ["avg", "med", "p(90)", "p(95)", "p(99)", "max"],
};

const aleatorio = (min, max) => Math.round(min + Math.random() * (max - min));

export default function () {
  const avaliacao = {
    area: AREAS[aleatorio(0, AREAS.length - 1)],
    anosExperiencia: aleatorio(0, 20),
    notaTeorica: aleatorio(0, 100),
    notaPratica: aleatorio(0, 100),
    cursosConcluidos: aleatorio(0, 15),
    autoavaliacao: aleatorio(1, 5),
  };

  const resposta = http.post(`${BASE_URL}/api/ml/classify`, JSON.stringify(avaliacao), {
    headers: { "Content-Type": "application/json" },
    tags: { endpoint: "classify" },
  });

  check(resposta, {
    "status 200": (r) => r.status === 200,
    "devolveu um nível": (r) => ["BASICO", "INTERMEDIARIO", "AVANCADO"].includes(r.json("nivel")),
  });

  sleep(0.5 + Math.random());
}
