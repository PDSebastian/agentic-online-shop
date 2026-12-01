import { getConfig } from '@/core/config/app-config';
import { ApiError, toApiError } from './api-error';

export type TokenProvider = () => Promise<string | null>;

let tokenProvider: TokenProvider = async () => null;

export function setTokenProvider(provider: TokenProvider): void {
  tokenProvider = provider;
}

export type Query = Record<string, string | number | undefined>;

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  query?: Query;
  body?: unknown;
}

export function buildUrl(baseUrl: string, path: string, query: Query = {}): string {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(query)) {
    if (value !== undefined) {
      params.set(key, String(value));
    }
  }
  const search = params.toString();
  return `${baseUrl}${path}${search ? `?${search}` : ''}`;
}

async function request<T>(baseUrl: string, path: string, options: RequestOptions): Promise<T> {
  const headers: Record<string, string> = {};
  const token = await tokenProvider();
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }
  if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }

  let response: Response;
  try {
    response = await fetch(buildUrl(baseUrl, path, options.query), {
      method: options.method ?? 'GET',
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
    });
  } catch {
    throw new ApiError(0, 'Serverul nu răspunde.');
  }

  const text = await response.text();
  const parsed: unknown = text ? parseJson(text) : null;
  if (!response.ok) {
    throw toApiError(response.status, parsed);
  }
  return parsed as T;
}

function parseJson(text: string): unknown {
  try {
    return JSON.parse(text);
  } catch {
    return null;
  }
}

export const api = {
  get: <T>(path: string, query?: Query) =>
    request<T>(getConfig().apiUrl, path, { query }),
  post: <T>(path: string, body?: unknown) =>
    request<T>(getConfig().apiUrl, path, { method: 'POST', body }),
  put: <T>(path: string, body?: unknown) =>
    request<T>(getConfig().apiUrl, path, { method: 'PUT', body }),
  delete: <T>(path: string) => request<T>(getConfig().apiUrl, path, { method: 'DELETE' }),
};

export const ai = {
  post: <T>(path: string, body?: unknown) =>
    request<T>(getConfig().aiUrl, path, { method: 'POST', body }),
};
