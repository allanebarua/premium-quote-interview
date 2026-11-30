export interface ProblemDetail {
  status: number
  title?: string
  detail?: string
  type?: string
  errors?: Record<string, string>
  requestId?: string
}

/** A non-2xx response, carrying the backend's problem body (field errors and request id included). */
export class ApiError extends Error {
  readonly status: number
  readonly problem: ProblemDetail

  constructor(status: number, problem: ProblemDetail) {
    super(problem.detail || problem.title || `Request failed with status ${status}`)
    this.name = 'ApiError'
    this.status = status
    this.problem = problem
  }

  get fieldErrors(): Record<string, string> {
    return this.problem.errors ?? {}
  }

  get requestId(): string | undefined {
    return this.problem.requestId
  }
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  body?: unknown
  signal?: AbortSignal
}

const baseUrl = import.meta.env.VITE_API_BASE_URL ?? ''

/**
 * Fetches JSON from the API. Non-2xx responses throw ApiError; network failures and aborts
 * propagate unchanged so callers can tell "server said no" from "never reached the server".
 */
export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const hasBody = options.body !== undefined
  const response = await fetch(`${baseUrl}${path}`, {
    method: options.method ?? 'GET',
    headers: {
      Accept: 'application/json, application/problem+json',
      ...(hasBody ? { 'Content-Type': 'application/json' } : {}),
    },
    body: hasBody ? JSON.stringify(options.body) : undefined,
    signal: options.signal,
  })

  if (!response.ok) {
    throw new ApiError(response.status, await readProblem(response))
  }
  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

async function readProblem(response: Response): Promise<ProblemDetail> {
  try {
    const body: unknown = await response.json()
    if (body !== null && typeof body === 'object' && !Array.isArray(body)) {
      return { ...body, status: response.status }
    }
  } catch {
    // Not JSON (e.g. a proxy's HTML error page).
  }
  return { status: response.status, title: response.statusText || undefined }
}

export const api = {
  get: <T>(path: string, signal?: AbortSignal) => request<T>(path, { signal }),
  post: <T>(path: string, body: unknown, signal?: AbortSignal) =>
    request<T>(path, { method: 'POST', body, signal }),
  put: <T>(path: string, body: unknown, signal?: AbortSignal) =>
    request<T>(path, { method: 'PUT', body, signal }),
  patch: <T>(path: string, body: unknown, signal?: AbortSignal) =>
    request<T>(path, { method: 'PATCH', body, signal }),
  delete: <T = void>(path: string, signal?: AbortSignal) =>
    request<T>(path, { method: 'DELETE', signal }),
}
