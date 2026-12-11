// Llamadas al backend. El token JWT se guarda en sessionStorage (se borra al cerrar la pestaña).
// Con VITE_USE_MOCK=true las llamadas se responden con datos de ejemplo (src/mock.ts).

import { mockRequest } from './mock'

export type Role = 'ADMIN' | 'ANALYST' | 'VIEWER'

export interface Session {
  token: string
  username: string
  role: Role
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
  description: string
  status: string
  discoveredAt: string | null
  targetDate: string | null
  assigneeId: number | null
  assetIds: number[]
  cvssVersion: string | null
  vector: string | null
  baseScore: number | null
  severity: string | null
}

export interface Asset {
  id: number
  code: string
  name: string
  type: string
  ownerId: number | null
  ownerUsername: string | null
  environment: string
  status: string
}

export interface VulnerabilityFilters {
  status?: string
  severity?: string
  assetId?: string
  minScore?: string
  maxScore?: string
  sort?: string
}

const KEY = 'vulnfollowup.session'
const USE_MOCK = import.meta.env.VITE_USE_MOCK === 'true'

export const isMockMode = USE_MOCK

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
  if (USE_MOCK) return mockRequest(path, init) as T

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

export const getAssets = () => request<Asset[]>('/api/assets')

export function getVulnerabilities(filters: VulnerabilityFilters = {}) {
  const params = new URLSearchParams({ sort: filters.sort || 'score' })
  for (const [key, value] of Object.entries(filters)) {
    if (key !== 'sort' && value) params.set(key, value)
  }
  return request<Vulnerability[]>(`/api/vulnerabilities?${params.toString()}`)
}