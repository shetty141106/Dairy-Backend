import { useEffect, useState } from 'react'
import { Navigate, Route, Routes, useNavigate } from 'react-router-dom'
import { AnimatePresence } from 'framer-motion'
import LoginPage from './pages/LoginPage'
import DashboardPage from './pages/DashboardPage'
import OrdersPage from './pages/OrdersPage'
import SubscriptionsPage from './pages/SubscriptionsPage'
import AppShell from './components/AppShell'
import ProtectedRoute from './components/ProtectedRoute'
import { getCurrentUser, login, type User } from './lib/auth'

function Placeholder({ title }: { title: string }) {
  return <section className="placeholder-page"><span className="panel-kicker">DAIRYOS MODULE</span><h1>{title}</h1><p>This workspace is being connected to its backend workflow in the next implementation milestone.</p><div className="placeholder-glow" /></section>
}

export default function App() {
  const [user, setUser] = useState<User | null>(null)
  const [checking, setChecking] = useState(Boolean(sessionStorage.getItem('dairyos.accessToken')))
  const navigate = useNavigate()

  useEffect(() => {
    if (!sessionStorage.getItem('dairyos.accessToken')) return
    getCurrentUser().then(setUser).catch(() => {
      sessionStorage.removeItem('dairyos.accessToken')
      sessionStorage.removeItem('dairyos.refreshToken')
      setUser(null)
    }).finally(() => setChecking(false))
  }, [])

  useEffect(() => {
    const unauthorized = () => { setUser(null); navigate('/login', { replace: true }) }
    window.addEventListener('dairyos:unauthorized', unauthorized)
    return () => window.removeEventListener('dairyos:unauthorized', unauthorized)
  }, [navigate])

  async function handleLogin(identifier: string, password: string) {
    const loggedInUser = await login(identifier, password)
    setUser(loggedInUser)
    navigate('/', { replace: true })
  }

  if (checking) return <div className="boot-screen"><div className="boot-mark">D</div><span>PREPARING YOUR WORKSPACE</span></div>

  return (
    <AnimatePresence mode="wait">
      <Routes>
        <Route path="/login" element={user ? <Navigate to="/" replace /> : <LoginPage onLogin={handleLogin} />} />
        <Route path="/" element={<ProtectedRoute><AppShell user={user || { id: 0, fullName: 'Workspace', roles: [], permissions: [] }} /></ProtectedRoute>}>
          <Route index element={<DashboardPage userName={user?.fullName || 'there'} />} />
          <Route path="orders" element={<OrdersPage user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="subscriptions" element={<SubscriptionsPage user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="inventory" element={<Placeholder title="Products & inventory" />} />
          <Route path="customers" element={<Placeholder title="Customers" />} />
          <Route path="deliveries" element={<Placeholder title="Deliveries" />} />
          <Route path="branches" element={<Placeholder title="Branches" />} />
          <Route path="settings" element={<Placeholder title="Settings" />} />
        </Route>
        <Route path="*" element={<Navigate to={user ? '/' : '/login'} replace />} />
      </Routes>
    </AnimatePresence>
  )
}