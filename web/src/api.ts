// Llamadas al backend. El token JWT se guarda en sessionStorage (se borra al cerrar la pestaña).

export interface Session {
  token: string
  username: string
  role: 'ADMIN' | 'ANALYST' | 'VIEWER'
  expiresAt: string
}

export interface ApiError {
  code: string
  message: string
  details?: string[]
}

export interface Dashboard {
  total: number
  bySeverity: Record<string, number>
  byStatus: Record<string, number>
}

export interface Vulnerability {
  id: number
  code: string
  cveId: string | null
  title: string
  status: string
  targetDate: string | null
  baseScore: number | null
  severity: string | null
}

const KEY = 'vulnfollowup.session'

export function getSession(): Session | null {
  const raw = sessionStorage.getItem(KEY)
  if (!raw) return null
  const s = JSON.parse(raw) as Session
  if (new Date(s.expiresAt) < new Date()) {
    sessionStorage.removeItem(KEY)
    return null
  }
  return s
}

export function logout() {
  sessionStorage.removeItem(KEY)
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  headers.set('Content-Type', 'application/json')
  const session = getSession()
  if (session) headers.set('Authorization', `Bearer ${session.token}`)

  const res = await fetch(path, { ...init, headers })
  if (!res.ok) {
    let err: ApiError = { code: String(res.status), message: res.statusText }
    try {
      err = await res.json()
    } catch {
      /* respuesta sin cuerpo JSON */
    }
    if (res.status === 401) logout()
    throw err
  }
  return res.json() as Promise<T>
}

export async function login(username: string, password: string): Promise<Session> {
  const s = await request<Session>('/api/auth/login', {
    method: 'POST',
    body: JSON.stringify({ username, password }),
  })
  sessionStorage.setItem(KEY, JSON.stringify(s))
  return s
}

export const getDashboard = () => request<Dashboard>('/api/dashboard')

export const getVulnerabilities = (status?: string) =>
  request<Vulnerability[]>(`/api/vulnerabilities?sort=score${status ? `&status=${status}` : ''}`)
