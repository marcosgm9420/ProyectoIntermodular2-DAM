import { useState, type FormEvent } from 'react'
import { login, type ApiError, type Session } from './api'

export default function LoginPage({ onLogin }: { onLogin: (s: Session) => void }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)

  async function submit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    setLoading(true)
    try {
      onLogin(await login(username, password))
    } catch (err) {
      setError((err as ApiError).message ?? 'No se ha podido iniciar sesión')
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="login">
      <h1>VulnFollowUp</h1>
      <p className="muted">Seguimiento de vulnerabilidades</p>
      <form onSubmit={submit}>
        <label>
          Usuario
          <input value={username} onChange={(e) => setUsername(e.target.value)} required autoFocus />
        </label>
        <label>
          Contraseña
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required />
        </label>
        <button disabled={loading}>{loading ? 'Entrando…' : 'Iniciar sesión'}</button>
        {error && <p className="error">{error}</p>}
      </form>
    </main>
  )
}
