import { useState } from 'react'
import { getSession, logout, type Session } from './api'
import LoginPage from './LoginPage'
import DashboardPage from './DashboardPage'

export default function App() {
  const [session, setSession] = useState<Session | null>(getSession())

  if (!session) return <LoginPage onLogin={setSession} />
  return (
    <DashboardPage
      session={session}
      onLogout={() => {
        logout()
        setSession(null)
      }}
    />
  )
}
