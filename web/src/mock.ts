// Datos de ejemplo para trabajar la interfaz sin backend.
// Se activa con VITE_USE_MOCK=true (ver web/.env.example). Con la API real no se usa.

import type { ApiError, Asset, Session, Vulnerability } from './api'

const USERS: Record<string, Session['role']> = {
  admin: 'ADMIN',
  analyst1: 'ANALYST',
  analyst2: 'ANALYST',
  viewer: 'VIEWER',
}

export const MOCK_ASSETS: Asset[] = [
  { id: 1, code: 'AST-001', name: 'API de pagos', type: 'API', ownerId: 2, ownerUsername: 'analyst1', environment: 'PRODUCTION', status: 'ACTIVE' },
  { id: 2, code: 'AST-002', name: 'Servidor de aplicaciones', type: 'SERVER', ownerId: 3, ownerUsername: 'analyst2', environment: 'PRODUCTION', status: 'ACTIVE' },
  { id: 3, code: 'AST-003', name: 'API de clientes', type: 'API', ownerId: 2, ownerUsername: 'analyst1', environment: 'PRODUCTION', status: 'ACTIVE' },
  { id: 5, code: 'AST-005', name: 'Base de datos de pruebas', type: 'DATABASE', ownerId: 2, ownerUsername: 'analyst1', environment: 'STAGING', status: 'ACTIVE' },
  { id: 7, code: 'AST-007', name: 'Portal de clientes', type: 'APPLICATION', ownerId: 2, ownerUsername: 'analyst1', environment: 'PRODUCTION', status: 'ACTIVE' },
]

const v = (
  id: number, title: string, status: string, score: number | null, severity: string | null,
  targetDate: string, assetIds: number[], cveId: string | null = null,
): Vulnerability => ({
  id,
  code: `VFU-${String(id).padStart(4, '0')}`,
  cveId,
  title,
  description: `Descripción de ejemplo de «${title}».`,
  status,
  discoveredAt: '2026-10-05',
  targetDate,
  assigneeId: 2,
  assetIds,
  cvssVersion: score === null ? null : '3.1',
  vector: score === null ? null : 'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H',
  baseScore: score,
  severity,
})

export const MOCK_VULNS: Vulnerability[] = [
  v(1, 'API de pagos sin autenticación', 'PENDING_REMEDIATION', 9.8, 'CRITICAL', '2026-12-15', [1]),
  v(2, 'Control de acceso insuficiente en el panel de administración', 'OPEN', 8.8, 'HIGH', '2026-12-20', [2]),
  v(3, 'Inyección SQL en el buscador de clientes', 'OPEN', 9.1, 'CRITICAL', '2026-12-18', [3], 'CVE-2026-1001'),
  v(4, 'Cifrado débil en la base de datos de pruebas', 'RESOLVED', 5.9, 'MEDIUM', '2026-11-30', [5]),
  v(5, 'Cabeceras de seguridad ausentes en el portal', 'OPEN', 4.3, 'MEDIUM', '2027-01-10', [7]),
  v(6, 'Versión obsoleta de librería de registros', 'PENDING_REMEDIATION', 7.5, 'HIGH', '2026-12-22', [2, 3], 'CVE-2026-2044'),
  v(7, 'Contraseñas por defecto en servidor de aplicaciones', 'CLOSED', 7.2, 'HIGH', '2026-11-15', [2]),
  v(8, 'Información sensible en trazas de error', 'OPEN', 3.1, 'LOW', '2027-01-20', [1]),
  v(9, 'Falta de límite de intentos de login', 'OPEN', null, null, '2027-01-05', [7]),
]

function fail(status: number, message: string): never {
  const err: ApiError = { code: String(status), message }
  throw err
}

function matches(vuln: Vulnerability, q: URLSearchParams): boolean {
  const status = q.get('status')
  const severity = q.get('severity')
  const assetId = q.get('assetId')
  const min = q.get('minScore')
  const max = q.get('maxScore')
  if (status && vuln.status !== status) return false
  if (severity && vuln.severity !== severity) return false
  if (assetId && !vuln.assetIds.includes(Number(assetId))) return false
  if (min && (vuln.baseScore ?? -1) < Number(min)) return false
  if (max && (vuln.baseScore ?? 11) > Number(max)) return false
  return true
}

export function mockRequest(path: string, init: RequestInit = {}): unknown {
  const url = new URL(path, 'http://mock')
  const method = (init.method ?? 'GET').toUpperCase()

  if (url.pathname === '/api/auth/login' && method === 'POST') {
    const { username, password } = JSON.parse(String(init.body)) as { username: string; password: string }
    if (!(username in USERS) || password !== 'Demo1234!') fail(401, 'Usuario o contraseña incorrectos')
    return {
      token: `mock-token-${username}`,
      username,
      role: USERS[username],
      expiresAt: new Date(Date.now() + 8 * 3600 * 1000).toISOString(),
    }
  }

  if (url.pathname === '/api/dashboard') {
    const count = (key: 'severity' | 'status') =>
      MOCK_VULNS.reduce<Record<string, number>>((acc, x) => {
        const k = x[key]
        if (k) acc[k] = (acc[k] ?? 0) + 1
        return acc
      }, {})
    return { total: MOCK_VULNS.length, bySeverity: count('severity'), byStatus: count('status') }
  }

  if (url.pathname === '/api/vulnerabilities' && method === 'GET') {
    const list = MOCK_VULNS.filter((x) => matches(x, url.searchParams))
    const sort = url.searchParams.get('sort')
    if (sort === 'date') list.sort((a, b) => (a.targetDate ?? '9').localeCompare(b.targetDate ?? '9'))
    else if (sort === 'code') list.sort((a, b) => a.code.localeCompare(b.code))
    else list.sort((a, b) => (b.baseScore ?? -1) - (a.baseScore ?? -1))
    return list
  }

  if (url.pathname === '/api/assets' && method === 'GET') return MOCK_ASSETS

  fail(404, `Ruta no disponible en modo demo: ${method} ${url.pathname}`)
}