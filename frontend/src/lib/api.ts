import { appConfig } from './config'

export interface ProblemDetail {
  type?: string
  title?: string
  status: number
  detail?: string
  instance?: string
  code?: string
  correlationId?: string
  fieldErrors?: Array<{ field: string; message: string }>
}

export class ApiClientError extends Error {
  readonly status: number
  readonly code: string
  readonly fieldErrors: Array<{ field: string; message: string }>

  constructor(problem: ProblemDetail) {
    super(problem.detail ?? problem.title ?? 'Request failed')
    this.status = problem.status
    this.code = problem.code ?? 'API_ERROR'
    this.fieldErrors = problem.fieldErrors ?? []
  }
}

export function readCookie(name: string): string | null {
  const prefix = `${name}=`
  const parts = document.cookie.split(';')
  for (const part of parts) {
    const trimmed = part.trim()
    if (trimmed.startsWith(prefix)) {
      return decodeURIComponent(trimmed.slice(prefix.length))
    }
  }
  return null
}

interface RequestOptions extends Omit<RequestInit, 'headers'> {
  accessToken?: string | null
  includeCsrf?: boolean
  headers?: Record<string, string>
}

export async function apiRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { accessToken, includeCsrf = false, headers = {}, ...init } = options
  const requestHeaders: Record<string, string> = {
    'Content-Type': 'application/json',
    ...headers,
  }

  if (accessToken) {
    requestHeaders['Authorization'] = `Bearer ${accessToken}`
  }

  if (includeCsrf) {
    const csrfToken = readCookie('opsflow_csrf')
    if (csrfToken) {
      requestHeaders['X-CSRF-Token'] = csrfToken
    }
  }

  const response = await fetch(`${appConfig.apiBaseUrl}${path}`, {
    ...init,
    credentials: 'include',
    headers: requestHeaders,
  })

  if (!response.ok) {
    let problem: ProblemDetail = {
      status: response.status,
      detail: response.statusText || 'Request failed',
    }
    try {
      const parsed = (await response.json()) as ProblemDetail
      problem = { ...problem, ...parsed }
    } catch {
      // Fallback to default problem object when body is not JSON
    }
    throw new ApiClientError(problem)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return (await response.json()) as T
}
