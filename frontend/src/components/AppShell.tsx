import { useEffect, useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { NavLink, Outlet, useLocation } from 'react-router-dom'
import { Activity, Boxes, LayoutDashboard, Clock3, LogOut, Menu, Milk, Search, Settings2, ShoppingBasket, Truck, Users, X, Wallet, UserCog, Handshake, ClipboardList, Package } from 'lucide-react'
import { motion } from 'framer-motion'
import type { User } from '../lib/auth'
import { logout } from '../lib/auth'

const navGroups = [
  { label: 'WORKSPACE', items: [{ label: 'Overview', path: '/', icon: LayoutDashboard }, { label: 'Orders', path: '/orders', icon: ShoppingBasket }, { label: 'Subscriptions', path: '/subscriptions', icon: Activity }] },
  { label: 'MANAGEMENT', items: [{ label: 'Products', path: '/products', icon: Package }, { label: 'Categories', path: '/categories', icon: Boxes }, { label: 'Inventory', path: '/inventory', icon: Boxes }, { label: 'Customers', path: '/customers', icon: Users }, { label: 'Deliveries', path: '/deliveries', icon: Truck }, { label: 'Staff', path: '/staff', icon: UserCog }, { label: 'Delivery partners', path: '/partners', icon: Handshake }, { label: 'Suppliers', path: '/suppliers', icon: Users }, { label: 'Purchases', path: '/purchases', icon: ClipboardList }, { label: 'Finance', path: '/finance', icon: Wallet }] },
  { label: 'CONFIGURATION', items: [{ label: 'Branches', path: '/branches', icon: Milk }, { label: 'Delivery slots', path: '/delivery-slots', icon: Clock3 }, { label: 'Settings', path: '/settings', icon: Settings2 }] },
]

export default function AppShell({ user }: { user: User }) {
  const queryClient = useQueryClient()
  const [mobileOpen, setMobileOpen] = useState(false)
  const [search, setSearch] = useState('')
  const location = useLocation()
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault()
        document.getElementById('workspace-search')?.focus()
      }
      if (event.key === 'Escape') setSearch('')
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [])
  const normalizedRoles = user.roles?.map(role => role.replace(/^ROLE_/, '')) || []
  const ownerAdmin = normalizedRoles.some(role => role === 'OWNER' || role === 'ADMIN')
  const visibleGroups = navGroups.map(group => ({
    ...group,
    items: group.items.filter(item => (ownerAdmin || !['/categories', '/suppliers'].includes(item.path))),
  }))
  const filteredGroups = visibleGroups
    .map(group => ({ ...group, items: group.items.filter(item => item.label.toLowerCase().includes(search.toLowerCase())) }))
    .filter(group => group.items.length > 0)
  const currentPage = navGroups.flatMap(group => group.items).find(item => item.path === location.pathname)?.label || 'Workspace'
  async function signOut() {
    try { await logout() } catch { /* local credentials are cleared even if the server logout fails */ }
    queryClient.clear()
    window.dispatchEvent(new Event('dairyos:logout'))
  }
  const roles = user.roles?.map(role => role.replace('ROLE_', '').replaceAll('_', ' ')).join(' · ') || 'TEAM MEMBER'
  return (
    <div className="app-shell">
      <aside className={`sidebar ${mobileOpen ? 'sidebar-open' : ''}`}>
        <div className="sidebar-brand"><div className="brand-mark"><Milk size={19} /></div><span>DAIRY<span className="brand-accent">OS</span></span><button className="mobile-close" onClick={() => setMobileOpen(false)}><X size={18} /></button></div>
        <div className="workspace-switch"><div className="workspace-avatar">D</div><div><strong>My Dairy</strong><span>OPERATIONS WORKSPACE</span></div></div>
        <nav className="side-nav">{filteredGroups.map(group => <div className="nav-group" key={group.label}><span className="nav-label">{group.label}</span>{group.items.map(item => <NavLink key={item.path} to={item.path} end={item.path === '/'} onClick={() => setMobileOpen(false)} className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}><item.icon size={17} strokeWidth={1.8} /><span>{item.label}</span>{item.path === '/' && <span className="nav-active-dot" />}</NavLink>)}</div>)}</nav>
        <div className="sidebar-bottom"><div className="system-status"><span className="status-pulse" /><div><strong>Secure workspace</strong><small>ROLE-BASED SESSION</small></div></div><div className="profile-row"><div className="profile-avatar">{user.fullName?.slice(0, 1).toUpperCase() || 'U'}</div><div className="profile-info"><strong>{user.fullName || 'Workspace user'}</strong><span>{roles}</span></div><button className="icon-button" onClick={signOut} title="Sign out"><LogOut size={16} /></button></div></div>
      </aside>
      {mobileOpen && <button className="mobile-scrim" onClick={() => setMobileOpen(false)} aria-label="Close navigation" />}
      <main className="main-area">
        <header className="topbar"><div className="topbar-left"><button className="mobile-menu" onClick={() => setMobileOpen(true)}><Menu size={20} /></button><div className="breadcrumb"><span>WORKSPACE</span><span className="breadcrumb-slash">/</span><strong>{currentPage}</strong></div></div><div className="topbar-actions"><label className="top-search" htmlFor="workspace-search"><Search size={15} /><input id="workspace-search" value={search} onChange={event => setSearch(event.target.value)} placeholder="Search pages..." /><kbd>Ctrl K</kbd></label><div className="topbar-divider" /><div className="top-user"><div className="profile-avatar">{user.fullName?.slice(0, 1).toUpperCase() || 'U'}</div><span>{user.fullName?.split(' ')[0] || 'Account'}</span></div></div></header>
        <motion.div className="page-content" initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.45, ease: 'easeOut' }}><Outlet /></motion.div>
      </main>
    </div>
  )
}