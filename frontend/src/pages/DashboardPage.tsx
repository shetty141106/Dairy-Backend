import { useQuery } from '@tanstack/react-query'
import { motion } from 'framer-motion'
import { Activity, ArrowDownRight, ArrowUpRight, CalendarDays, ChevronDown, CircleAlert, Clock3, Droplets, PackageCheck, RefreshCw, ShoppingBag, Truck } from 'lucide-react'
import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import api from '../lib/api'

type Summary = { date: string; todaySales: number; totalTodayOrders: number; ordersByStatus: Record<string, number>; activeSubscriptions: number; deliveriesDone: number; deliveriesPending: number }
type Alerts = { lowStock: unknown[]; expiringBatches: unknown[]; stockShortageOrders: unknown[]; failedDeliveries: unknown[] }

const money = (value?: number) => new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(value || 0)
const dateLabel = new Intl.DateTimeFormat('en-IN', { weekday: 'long', day: 'numeric', month: 'long' }).format(new Date())

export default function DashboardPage({ userName }: { userName: string }) {
  const summary = useQuery({ queryKey: ['dashboard-summary'], queryFn: async () => (await api.get<Summary>('/api/v1/admin/reports/summary')).data })
  const alerts = useQuery({ queryKey: ['dashboard-alerts'], queryFn: async () => (await api.get<Alerts>('/api/v1/admin/reports/alerts')).data })
  const data = summary.data
  const stats = [
    { label: "TODAY'S SALES", value: money(data?.todaySales), icon: Droplets, note: 'Sales recorded today', color: 'mint' },
    { label: 'ORDERS TODAY', value: data?.totalTodayOrders ?? '—', icon: ShoppingBag, note: 'Orders across your scope', color: 'blue' },
    { label: 'ACTIVE SUBSCRIPTIONS', value: data?.activeSubscriptions ?? '—', icon: RefreshCw, note: 'Recurring customers', color: 'violet' },
    { label: 'DELIVERIES COMPLETED', value: data?.deliveriesDone ?? '—', icon: PackageCheck, note: `${data?.deliveriesPending ?? '—'} pending delivery`, color: 'amber' },
  ]
  const statusEntries = Object.entries(data?.ordersByStatus || {})
  return (
    <div className="dashboard-page">
      <div className="dashboard-heading"><div><div className="eyebrow dashboard-eyebrow"><span className="pulse-dot" /> LIVE BUSINESS OVERVIEW</div><h1>Good {new Date().getHours() < 12 ? 'morning' : new Date().getHours() < 17 ? 'afternoon' : 'evening'}, {userName.split(' ')[0] || 'there'}<span className="heading-period">.</span></h1><p>Here's what's happening across your dairy today.</p></div><div className="heading-actions"><div className="date-chip"><CalendarDays size={15} />{dateLabel}</div><button className="outline-button" onClick={() => { void summary.refetch(); void alerts.refetch() }}><RefreshCw size={14} /> Refresh</button></div></div>
      {summary.isError && <div className="notice-error"><CircleAlert size={17} /><span>Dashboard data couldn't be loaded. Check your backend connection and permissions.</span><button onClick={() => void summary.refetch()}>Retry</button></div>}
      <div className="stats-grid">{stats.map((stat, i) => <motion.article className="stat-card" key={stat.label} initial={{ opacity: 0, y: 18 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: i * 0.08, duration: 0.5 }} whileHover={{ y: -5, transition: { duration: 0.2 } }}><div className="stat-top"><span>{stat.label}</span><div className={`stat-icon ${stat.color}`}><stat.icon size={17} /></div></div><strong className="stat-value">{summary.isLoading ? <span className="skeleton skeleton-value" /> : stat.value}</strong><div className="stat-foot"><span className="stat-note">{stat.note}</span><span className="stat-spark"><ArrowUpRight size={14} /></span></div><div className="stat-shine" /></motion.article>)}</div>
      <div className="dashboard-grid"><section className="panel revenue-panel"><div className="panel-heading"><div><span className="panel-kicker">PERFORMANCE</span><h2>Business pulse</h2></div><button className="select-chip">Today <ChevronDown size={14} /></button></div><div className="chart-empty"><div className="chart-orb"><Activity size={24} /></div><strong>Your business, in real time.</strong><span>Historical sales analytics will appear here as reporting endpoints are connected.</span></div><div className="chart-foot"><span><i className="legend-dot" /> Today's activity</span><span>Live summary · {data?.date || '—'}</span></div></section>
        <section className="panel orders-panel"><div className="panel-heading"><div><span className="panel-kicker">ORDER FLOW</span><h2>Orders by status</h2></div><ShoppingBag size={18} className="panel-muted-icon" /></div>{summary.isLoading ? <div className="status-loading"><span className="skeleton" /><span className="skeleton" /><span className="skeleton" /></div> : statusEntries.length ? <div className="status-list">{statusEntries.map(([status, count]) => <div className="status-row" key={status}><span className="status-name"><i className="status-dot" />{status.replaceAll('_', ' ')}</span><strong>{count}</strong></div>)}</div> : <div className="panel-empty">No order activity to display yet.</div>}</section>
      </div>
      <div className="bottom-grid"><section className="panel delivery-panel"><div className="panel-heading"><div><span className="panel-kicker">FULFILMENT</span><h2>Delivery overview</h2></div><Truck size={18} className="panel-muted-icon" /></div><div className="delivery-metrics"><div><strong>{data?.deliveriesDone ?? '—'}</strong><span>COMPLETED</span></div><div><strong>{data?.deliveriesPending ?? '—'}</strong><span>PENDING</span></div></div><div className="delivery-track"><span style={{ width: data && data.deliveriesDone + data.deliveriesPending > 0 ? `${(data.deliveriesDone / (data.deliveriesDone + data.deliveriesPending)) * 100}%` : '0%' }} /></div><p className="delivery-caption">Completion progress for today's deliveries</p></section>
        <section className="panel alerts-panel"><div className="panel-heading"><div><span className="panel-kicker">NEEDS ATTENTION</span><h2>Operations alerts</h2></div><CircleAlert size={18} className="panel-muted-icon" /></div>{alerts.isLoading ? <div className="panel-empty">Scanning operations…</div> : alerts.isError ? <div className="panel-empty">Alerts are temporarily unavailable.</div> : <div className="alert-list"><div><span className="alert-indicator warning" /><span>Low stock items</span><strong>{alerts.data?.lowStock?.length ?? 0}</strong></div><div><span className="alert-indicator amber" /><span>Expiring batches</span><strong>{alerts.data?.expiringBatches?.length ?? 0}</strong></div><div><span className="alert-indicator danger" /><span>Failed deliveries</span><strong>{alerts.data?.failedDeliveries?.length ?? 0}</strong></div><div><span className="alert-indicator blue" /><span>Stock shortages</span><strong>{alerts.data?.stockShortageOrders?.length ?? 0}</strong></div></div>}</section></div>
      <div className="dashboard-footnote"><span><i className="status-pulse" /> DATA CONNECTED TO YOUR DAIRYOS API</span><span>Last refreshed {summary.dataUpdatedAt ? new Date(summary.dataUpdatedAt).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' }) : '—'}</span></div>
    </div>
  )
}