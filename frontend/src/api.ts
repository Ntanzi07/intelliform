// Toda chamada passa pelo gateway (/api/<servico>/...). O nginx repassa /api para o gateway.

const TOKEN_KEY = "intelliform.token";
const USER_KEY = "intelliform.usuario";

export type Papel = "ADMIN" | "GESTOR" | "COLABORADOR";
export interface Usuario {
  id: string;
  nome: string;
  email: string;
  papel: Papel;
}
export interface Pagina<T> {
  itens: T[];
  pagina: number;
  tamanho: number;
  total: number;
  totalPaginas: number;
}

export class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message);
  }
}

export function getUsuario(): Usuario | null {
  const raw = localStorage.getItem(USER_KEY);
  return raw && localStorage.getItem(TOKEN_KEY) ? (JSON.parse(raw) as Usuario) : null;
}

export function salvarSessao(token: string, usuario: Usuario) {
  localStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(USER_KEY, JSON.stringify(usuario));
}

export function encerrarSessao() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}

export async function api<T>(path: string, options: { method?: string; body?: unknown } = {}): Promise<T> {
  const token = localStorage.getItem(TOKEN_KEY);
  const headers: Record<string, string> = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (options.body !== undefined) headers["Content-Type"] = "application/json";

  const response = await fetch(`/api${path}`, {
    method: options.method ?? "GET",
    headers,
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  });

  if (response.status === 401 && token) {
    encerrarSessao();
    window.location.assign("/login");
  }
  if (!response.ok) {
    throw new ApiError(response.status, await mensagemDeErro(response));
  }
  return response.status === 204 ? (undefined as T) : ((await response.json()) as T);
}

export const apiGet = <T,>(path: string) => api<T>(path);

async function mensagemDeErro(response: Response): Promise<string> {
  try {
    const corpo = await response.json();
    return corpo.detail ?? corpo.message ?? `Erro ${response.status}`;
  } catch {
    return response.status >= 500 ? "Serviço indisponível. Tente de novo em instantes." : `Erro ${response.status}`;
  }
}
