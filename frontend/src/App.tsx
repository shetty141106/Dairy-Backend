import { useEffect, useState } from 'react'
import { Navigate, Route, Routes, useNavigate } from 'react-router-dom'
import { AnimatePresence } from 'framer-motion'
import LoginPage from './pages/LoginPage'
import DashboardPage from './pages/DashboardPage'
import OrdersPage from './pages/OrdersPage'
import SubscriptionsPage from './pages/SubscriptionsPage'
import AdminModulePage from './pages/AdminModulePage'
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
          <Route path="inventory" element={<AdminModulePage module="inventory" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="products" element={<AdminModulePage module="products" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="categories" element={<AdminModulePage module="categories" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="customers" element={<AdminModulePage module="customers" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="deliveries" element={<AdminModulePage module="deliveries" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="branches" element={<AdminModulePage module="branches" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="settings" element={<AdminModulePage module="settings" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="staff" element={<AdminModulePage module="staff" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="partners" element={<AdminModulePage module="partners" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="suppliers" element={<AdminModulePage module="suppliers" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="purchases" element={<AdminModulePage module="purchases" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="finance" element={<AdminModulePage module="finance" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
        </Route>
        <Route path="*" element={<Navigate to={user ? '/' : '/login'} replace />} />
      </Routes>
    </AnimatePresence>
  )
}