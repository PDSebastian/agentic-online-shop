export const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080'
export const AI_URL = import.meta.env.VITE_AI_URL ?? 'http://localhost:8081'

const TOKEN_KEY = 'token'

export interface ApiError extends Error {
  status: number
  detail: string
  errors: Record<string, string>
}

export function isApiError(error: unknown): error is ApiError {
  return error instanceof Error && 'status' in error && 'detail' in error
}

export function errorMessage(error: unknown) {
  return isApiError(error) ? error.detail : 'A apărut o eroare neașteptată.'
}

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token: string) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
}

interface RequestOptions {
  method?: string
  body?: unknown
  baseUrl?: string
}

export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', body, baseUrl = API_URL } = options
  const headers: Record<string, string> = {}
  const token = getToken()
  if (token) {
    headers.Authorization = `Bearer ${token}`
  }
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }

  let response: Response
  try {
    response = await fetch(`${baseUrl}${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw Object.assign(new Error('Serverul nu răspunde.'), {
      status: 0,
      detail: 'Serverul nu răspunde.',
      errors: {},
    })
  }

  if (!response.ok) {
    const problem = await response.json().catch(() => ({}))
    const detail = problem.detail ?? `Eroare ${response.status}`
    throw Object.assign(new Error(detail), {
      status: response.status,
      detail,
      errors: problem.errors ?? {},
    })
  }

  if (response.status === 204) {
    return undefined as T
  }
  return response.json()
}
