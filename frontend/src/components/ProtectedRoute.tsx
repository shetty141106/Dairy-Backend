import { Navigate } from 'react-router-dom'
import type { ReactNode } from 'react'

export default function ProtectedRoute({ children }: { children: ReactNode }) {
  return sessionStorage.getItem('dairyos.accessToken') ? <>{children}</> : <Navigate to="/login" replace />
}