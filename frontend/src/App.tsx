import { useEffect, useState } from 'react'
import { Navigate, Route, Routes, useNavigate } from 'react-router-dom'
import { AnimatePresence } from 'framer-motion'
import { useQueryClient } from '@tanstack/react-query'
import LoginPage from './pages/LoginPage'
import DashboardPage from './pages/DashboardPage'
import OrdersPage from './pages/OrdersPage'
import SubscriptionsPage from './pages/SubscriptionsPage'
import AdminModulePage from './pages/AdminModulePage'
import DeliveryPartnersPage from './pages/DeliveryPartnersPage'
import DeliveryRunsPage from './pages/DeliveryRunsPage'
import InventoryPage from './pages/InventoryPage'
import DeliverySlotsPage from './pages/DeliverySlotsPage'
import AppShell from './components/AppShell'
import ProtectedRoute from './components/ProtectedRoute'
import { getCurrentUser, login, type User } from './lib/auth'


export default function App() {
  const queryClient = useQueryClient()
  const [user, setUser] = useState<User | null>(null)
  const [checking, setChecking] = useState(Boolean(sessionStorage.getItem('dairyos.accessToken')))
  const navigate = useNavigate()

  useEffect(() => {
    if (!sessionStorage.getItem('dairyos.accessToken')) return
    getCurrentUser().then(setUser).catch(() => {
      queryClient.clear()
      sessionStorage.removeItem('dairyos.accessToken')
      sessionStorage.removeItem('dairyos.refreshToken')
      setUser(null)
    }).finally(() => setChecking(false))
  }, [queryClient])

  useEffect(() => {
    const endSession = () => {
      queryClient.clear()
      setUser(null)
      navigate('/login', { replace: true })
    }
    window.addEventListener('dairyos:unauthorized', endSession)
    window.addEventListener('dairyos:logout', endSession)
    return () => {
      window.removeEventListener('dairyos:unauthorized', endSession)
      window.removeEventListener('dairyos:logout', endSession)
    }
  }, [navigate, queryClient])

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
        <Route path="/" element={<ProtectedRoute user={user}><AppShell user={user!} /></ProtectedRoute>}>
          <Route index element={<DashboardPage userName={user?.fullName || 'there'} />} />
          <Route path="orders" element={<OrdersPage user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="subscriptions" element={<SubscriptionsPage user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="inventory" element={<InventoryPage user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="products" element={<AdminModulePage module="products" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="categories" element={<AdminModulePage module="categories" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="customers" element={<AdminModulePage module="customers" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="deliveries" element={<DeliveryRunsPage user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="branches" element={<AdminModulePage module="branches" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="delivery-slots" element={<DeliverySlotsPage user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="settings" element={<AdminModulePage module="settings" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="staff" element={<AdminModulePage module="staff" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="partners" element={<DeliveryPartnersPage user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="suppliers" element={<AdminModulePage module="suppliers" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="purchases" element={<AdminModulePage module="purchases" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
          <Route path="finance" element={<AdminModulePage module="finance" user={user || { id: 0, fullName: "Workspace", roles: [], permissions: [] }} />} />
        </Route>
        <Route path="*" element={<Navigate to={user ? '/' : '/login'} replace />} />
      </Routes>
    </AnimatePresence>
  )
}