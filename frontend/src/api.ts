// Toda chamada passa pelo gateway (/api/<servico>/...). O nginx repassa /api para o gateway.
export async function apiGet<T>(path: string): Promise<T> {
  const response = await fetch(`/api${path}`, {
    headers: authHeaders(),
  });
  if (!response.ok) {
    throw new Error(`${response.status} ${response.statusText}`);
  }
  return response.json() as Promise<T>;
}

function authHeaders(): HeadersInit {
  const token = localStorage.getItem("intelliform.token");
  return token ? { Authorization: `Bearer ${token}` } : {};
}
