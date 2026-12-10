import { useEffect, useState } from 'react'
import { getDashboard, getVulnerabilities, type ApiError, type Dashboard, type Session, type Vulnerability } from './api'

const SEVERITIES = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW']
const STATUSES = ['', 'OPEN', 'PENDING_REMEDIATION', 'RESOLVED', 'CLOSED']

export default function DashboardPage({ session, onLogout }: { session: Session; onLogout: () => void }) {
  const [dashboard, setDashboard] = useState<Dashboard | null>(null)
  const [vulns, setVulns] = useState<Vulnerability[]>([])
  const [status, setStatus] = useState('')
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    getDashboard().then(setDashboard).catch((e: ApiError) => setError(e.message))
  }, [])

  useEffect(() => {
    getVulnerabilities(status || undefined).then(setVulns).catch((e: ApiError) => setError(e.message))
  }, [status])

  return (
    <>
      <header>
        <strong>VulnFollowUp</strong>
        <span>
          {session.username} ({session.role}) <button onClick={onLogout}>Salir</button>
        </span>
      </header>
      <main>
        {error && <p className="error">{error}</p>}
        {dashboard && (
          <section className="cards">
            <div className="card"><b>{dashboard.total}</b>Total</div>
            {SEVERITIES.map((s) => (
              <div key={s} className={`card sev-${s}`}><b>{dashboard.bySeverity[s] ?? 0}</b>{s}</div>
            ))}
          </section>
        )}
        <section>
          <h2>Vulnerabilidades</h2>
          <select value={status} onChange={(e) => setStatus(e.target.value)}>
            {STATUSES.map((s) => <option key={s} value={s}>{s || 'Todos los estados'}</option>)}
          </select>
          <table>
            <thead>
              <tr><th>Código</th><th>CVE</th><th>Título</th><th>Severidad</th><th>Estado</th><th>Fecha objetivo</th></tr>
            </thead>
            <tbody>
              {vulns.map((v) => (
                <tr key={v.id}>
                  <td>{v.code}</td>
                  <td>{v.cveId ?? '—'}</td>
                  <td>{v.title}</td>
                  <td><span className={`chip sev-${v.severity}`}>{v.severity} {v.baseScore}</span></td>
                  <td>{v.status}</td>
                  <td>{v.targetDate ?? '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      </main>
    </>
  )
}
