import type { ReactNode } from 'react'
import { isMockMode, type Session } from './api'
import { ROLE_LABEL } from './labels'

export type Page = 'dashboard' | 'vulnerabilities'

const NAV: { page: Page; label: string }[] = [
  { page: 'dashboard', label: 'Panel' },
  { page: 'vulnerabilities', label: 'Vulnerabilidades' },
]

interface Props {
  session: Session
  page: Page
  onNavigate: (page: Page) => void
  onLogout: () => void
  children: ReactNode
}

export default function Layout({ session, page, onNavigate, onLogout, children }: Props) {
  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand">VulnFollowUp</div>
        <nav>
          {NAV.map((item) => (
            <button
              key={item.page}
              className={item.page === page ? 'nav-item active' : 'nav-item'}
              onClick={() => onNavigate(item.page)}
            >
              {item.label}
            </button>
          ))}
        </nav>
        <div className="user-box">
          <strong>{session.username}</strong>
          <span>{ROLE_LABEL[session.role]}</span>
          <button className="secondary" onClick={onLogout}>Cerrar sesión</button>
        </div>
      </aside>
      <div className="content">
        {isMockMode && <div className="demo-banner">Modo demo: datos de ejemplo, sin conexión al backend</div>}
        {children}
      </div>
    </div>
  )
}