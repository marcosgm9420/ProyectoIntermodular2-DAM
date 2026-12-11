// Textos en español para los valores en inglés que devuelve la API.

export const STATUS_LABEL: Record<string, string> = {
  OPEN: 'Abierta',
  PENDING_REMEDIATION: 'Pendiente de remediar',
  RESOLVED: 'Resuelta',
  CLOSED: 'Cerrada',
}

export const SEVERITY_LABEL: Record<string, string> = {
  CRITICAL: 'Crítica',
  HIGH: 'Alta',
  MEDIUM: 'Media',
  LOW: 'Baja',
  NONE: 'Ninguna',
}

export const ROLE_LABEL: Record<string, string> = {
  ADMIN: 'Administrador',
  ANALYST: 'Analista',
  VIEWER: 'Lector',
}

export const SEVERITIES = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW']
export const STATUSES = ['OPEN', 'PENDING_REMEDIATION', 'RESOLVED', 'CLOSED']