/** API client: the frontend talks ONLY to the core gateway. */
export const API_BASE = process.env.NEXT_PUBLIC_API_BASE || "http://localhost:8080/api/v1";
export const CDN_BASE = process.env.NEXT_PUBLIC_CDN_BASE || "http://localhost:8081/cdn";

export interface TokenPair {
  accessToken: string;
  refreshToken: string;
}

export function saveTokens(tokens: TokenPair) {
  localStorage.setItem("erp.accessToken", tokens.accessToken);
  localStorage.setItem("erp.refreshToken", tokens.refreshToken);
}

export function accessToken(): string | null {
  if (typeof window === "undefined") return null;
  return localStorage.getItem("erp.accessToken");
}

export function clearTokens() {
  localStorage.removeItem("erp.accessToken");
  localStorage.removeItem("erp.refreshToken");
}

export class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message);
  }
}

async function refreshTokens(): Promise<boolean> {
  const refreshToken = typeof window === "undefined" ? null : localStorage.getItem("erp.refreshToken");
  if (!refreshToken) return false;
  const response = await fetch(`${API_BASE}/auth/refresh`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ refreshToken }),
  });
  if (!response.ok) return false;
  const tokens = await response.json();
  saveTokens(tokens);
  return true;
}

export async function api<T = unknown>(path: string, options: RequestInit = {}, retry = true): Promise<T> {
  const headers = new Headers(options.headers);
  headers.set("Content-Type", "application/json");
  const token = accessToken();
  if (token) headers.set("Authorization", `Bearer ${token}`);
  const response = await fetch(`${API_BASE}${path}`, { ...options, headers });
  if (response.status === 401 && retry && (await refreshTokens())) {
    return api<T>(path, options, false);
  }
  if (!response.ok) {
    let message = `HTTP ${response.status}`;
    try {
      const body = await response.json();
      message = body.error?.message || message;
    } catch {
      /* keep default */
    }
    throw new ApiError(response.status, message);
  }
  if (response.status === 204) return undefined as T;
  return (await response.json()) as T;
}

export async function gateway<T = unknown>(service: string, path: string, options: RequestInit = {}): Promise<T> {
  return api<T>(`/gateway/${service}${path}`, options);
}
