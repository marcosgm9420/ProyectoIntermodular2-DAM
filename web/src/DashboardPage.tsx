import { useEffect, useState } from 'react'
import { getDashboard, type ApiError, type Dashboard } from './api'
import { SEVERITIES, SEVERITY_LABEL, STATUSES, STATUS_LABEL } from './labels'

export default function DashboardPage() {
  const [data, setData] = useState<Dashboard | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    getDashboard().then(setData).catch((e: ApiError) => setError(e.message))
  }, [])

  return (
    <main>
      <h1>Panel</h1>
      {error && <p className="error">{error}</p>}
      {!data && !error && <p className="muted">Cargando…</p>}
      {data && (
        <>
          <section className="cards">
            <div className="card total"><b>{data.total}</b><span>Total</span></div>
            {SEVERITIES.map((s) => (
              <div key={s} className={`card sev-${s}`}>
                <b>{data.bySeverity[s] ?? 0}</b>
                <span>{SEVERITY_LABEL[s]}</span>
              </div>
            ))}
          </section>
          <h2>Por estado</h2>
          <section className="cards">
            {STATUSES.map((s) => (
              <div key={s} className="card">
                <b>{data.byStatus[s] ?? 0}</b>
                <span>{STATUS_LABEL[s]}</span>
              </div>
            ))}
          </section>
        </>
      )}
    </main>
  )
}