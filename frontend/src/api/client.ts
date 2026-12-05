const BASE = '/api'

// Process all api requests from the website

export class ApiError extends Error {
  status: number
  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

function readCsrfCookie(): string | null {
  const c = document.cookie.split('; ').find(x => x.startsWith('XSRF-TOKEN='))
  return c ? decodeURIComponent(c.substring('XSRF-TOKEN='.length)) : null
}

async function csrfToken(): Promise<string> {
  // The cookie is missing on first load and right after login (Spring rotates it).
  if (!readCsrfCookie()) await fetch(BASE + '/auth/csrf')
  return readCsrfCookie() ?? ''
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? 'GET').toUpperCase()
  const headers = new Headers(init.headers)
  if (method !== 'GET' && method !== 'HEAD') {
    headers.set('X-XSRF-TOKEN', await csrfToken())
  }
  const res = await fetch(BASE + path, { ...init, method, headers })
  console.log(res)
  if (!res.ok) {
    console.log("ERRROR CODE THROWN")
    throw new ApiError(res.status, await res.text())
  }

  const text = await res.text()
  return (text ? JSON.parse(text) : undefined) as T
}

export const api = {
    get: <T,>(path: string) => request<T>(path),

    post: <T,>(path: string, body: unknown) =>
        request<T>(path, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body),
        }),

    patch: <T,>(path: string, body: unknown) =>
        request<T>(path, {
            method: 'PATCH',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body),
        }),
}

export const auth = {
  // Form login expects form fields, not JSON.
  login: (username: string, password: string) =>
    request<void>('/auth/login', {
      method: 'POST',
      body: new URLSearchParams({ username, password }),
    }),
  logout: () => request<void>('/auth/logout', { method: 'POST' }),
    me: () => request<{
        userId: number
        username: string
        role: string
    }>('/auth/me'),
}
