import { useEffect, useState } from 'react'
import {
  getAssets, getVulnerabilities,
  type ApiError, type Asset, type Vulnerability, type VulnerabilityFilters,
} from './api'
import { SEVERITIES, SEVERITY_LABEL, STATUSES, STATUS_LABEL } from './labels'

const EMPTY: VulnerabilityFilters = { status: '', severity: '', assetId: '', minScore: '', maxScore: '', sort: 'score' }

export default function VulnerabilitiesPage() {
  const [filters, setFilters] = useState<VulnerabilityFilters>(EMPTY)
  const [vulns, setVulns] = useState<Vulnerability[]>([])
  const [assets, setAssets] = useState<Asset[]>([])
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    getAssets().then(setAssets).catch(() => setAssets([]))
  }, [])

  useEffect(() => {
    setLoading(true)
    getVulnerabilities(filters)
      .then((list) => { setVulns(list); setError(null) })
      .catch((e: ApiError) => setError(e.message))
      .finally(() => setLoading(false))
  }, [filters])

  const set = (key: keyof VulnerabilityFilters) => (value: string) => setFilters({ ...filters, [key]: value })

  return (
    <main>
      <h1>Vulnerabilidades</h1>

      <section className="filters">
        <label>Estado
          <select value={filters.status} onChange={(e) => set('status')(e.target.value)}>
            <option value="">Todos</option>
            {STATUSES.map((s) => <option key={s} value={s}>{STATUS_LABEL[s]}</option>)}
          </select>
        </label>
        <label>Severidad
          <select value={filters.severity} onChange={(e) => set('severity')(e.target.value)}>
            <option value="">Todas</option>
            {SEVERITIES.map((s) => <option key={s} value={s}>{SEVERITY_LABEL[s]}</option>)}
          </select>
        </label>
        <label>Activo
          <select value={filters.assetId} onChange={(e) => set('assetId')(e.target.value)}>
            <option value="">Todos</option>
            {assets.map((a) => <option key={a.id} value={a.id}>{a.code} · {a.name}</option>)}
          </select>
        </label>
        <label>Puntuación mín.
          <input type="number" min={0} max={10} step={0.1} value={filters.minScore} onChange={(e) => set('minScore')(e.target.value)} />
        </label>
        <label>Puntuación máx.
          <input type="number" min={0} max={10} step={0.1} value={filters.maxScore} onChange={(e) => set('maxScore')(e.target.value)} />
        </label>
        <label>Ordenar por
          <select value={filters.sort} onChange={(e) => set('sort')(e.target.value)}>
            <option value="score">Puntuación</option>
            <option value="date">Fecha objetivo</option>
            <option value="code">Código</option>
          </select>
        </label>
        <button className="secondary" onClick={() => setFilters(EMPTY)}>Limpiar</button>
      </section>

      {error && <p className="error">{error}</p>}

      <div className="table-wrap">
        <table>
          <thead>
            <tr><th>Código</th><th>CVE</th><th>Título</th><th>Severidad</th><th>Estado</th><th>Fecha objetivo</th></tr>
          </thead>
          <tbody>
            {vulns.map((x) => (
              <tr key={x.id}>
                <td><code>{x.code}</code></td>
                <td>{x.cveId ?? '—'}</td>
                <td>{x.title}</td>
                <td>
                  {x.severity
                    ? <span className={`chip sev-${x.severity}`}>{SEVERITY_LABEL[x.severity]} · {x.baseScore}</span>
                    : <span className="chip">Sin valorar</span>}
                </td>
                <td><span className={`status status-${x.status}`}>{STATUS_LABEL[x.status] ?? x.status}</span></td>
                <td>{x.targetDate ?? '—'}</td>
              </tr>
            ))}
            {!loading && vulns.length === 0 && (
              <tr><td colSpan={6} className="muted empty">No hay vulnerabilidades con esos filtros.</td></tr>
            )}
          </tbody>
        </table>
      </div>
      <p className="muted">{vulns.length} resultado(s)</p>
    </main>
  )
}