import type { ReactNode } from 'react'
import { useState } from 'react'
import { Navigate } from 'react-router-dom'
import type { User } from '../lib/auth'
import { logout } from '../lib/auth'

export default function ProtectedRoute({ children, user }: { children: ReactNode; user: User | null }) {
  const [signingOut, setSigningOut] = useState(false)
  if (!sessionStorage.getItem('dairyos.accessToken')) return <Navigate to="/login" replace />

  const roles = user?.roles?.map(role => role.replace(/^ROLE_/, '')) ?? []
  const canUseAdminWorkspace = roles.some(role => ['OWNER', 'ADMIN', 'BRANCH_MANAGER'].includes(role))

  if (!canUseAdminWorkspace) {
    async function leaveWorkspace() {
      setSigningOut(true)
      try {
        await logout()
      } catch {
        // Local credentials are cleared by logout even if the server is unreachable.
      } finally {
        window.dispatchEvent(new Event('dairyos:logout'))
        setSigningOut(false)
      }
    }

    return (
      <main className="access-denied-screen">
        <div className="access-denied-card">
          <span className="panel-kicker">DAIRYOS · ADMIN PORTAL</span>
          <h1>Workspace access restricted</h1>
          <p>This workspace is available to owners, admins and branch managers. Sign out and use the application assigned to your account.</p>
          <button className="sign-in-button" type="button" disabled={signingOut} onClick={() => void leaveWorkspace()}>
            {signingOut ? 'SIGNING OUT…' : 'SIGN OUT'}
          </button>
        </div>
      </main>
    )
  }

  return <>{children}</>
}
