import { useEffect, useState } from 'react'
import { getSession, logout, type Session } from './api'
import Layout, { type Page } from './Layout'
import LoginPage from './LoginPage'
import DashboardPage from './DashboardPage'
import VulnerabilitiesPage from './VulnerabilitiesPage'

// Navegación sencilla con el hash de la URL (#/vulnerabilities), sin librería de rutas.
function pageFromHash(): Page {
  return location.hash === '#/vulnerabilities' ? 'vulnerabilities' : 'dashboard'
}

export default function App() {
  const [session, setSession] = useState<Session | null>(getSession())
  const [page, setPage] = useState<Page>(pageFromHash())

  useEffect(() => {
    const onHash = () => setPage(pageFromHash())
    window.addEventListener('hashchange', onHash)
    return () => window.removeEventListener('hashchange', onHash)
  }, [])

  if (!session) return <LoginPage onLogin={setSession} />

  return (
    <Layout
      session={session}
      page={page}
      onNavigate={(p) => { location.hash = p === 'dashboard' ? '#/' : `#/${p}` }}
      onLogout={() => {
        logout()
        setSession(null)
      }}
    >
      {page === 'dashboard' ? <DashboardPage /> : <VulnerabilitiesPage />}
    </Layout>
  )
}