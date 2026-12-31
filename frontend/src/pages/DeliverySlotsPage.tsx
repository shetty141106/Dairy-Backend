import { useEffect, useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { AlertTriangle, Clock3, LoaderCircle, Pencil, Plus, RefreshCw, Search, Trash2, X } from 'lucide-react'
import { adminApi } from '../lib/adminApi'
import type { User } from '../lib/auth'

type Branch = { id: number; code: string; name: string; status: string }
type Slot = { id: number; branchId: number; name: string; startTime: string; endTime: string; cutoffTime: string; cutoffDaysBefore: number; status: string }
type SlotForm = { name: string; startTime: string; endTime: string; cutoffTime: string; cutoffDaysBefore: number }
const emptyForm: SlotForm = { name: '', startTime: '06:00', endTime: '09:00', cutoffTime: '21:00', cutoffDaysBefore: 1 }
const message = (e: unknown) => (e as { response?: { data?: { message?: string; detail?: string } } })?.response?.data?.message || (e as { response?: { data?: { detail?: string } } })?.response?.data?.detail || (e instanceof Error ? e.message : 'The request failed. Please try again.')
const time = (value: string) => value?.slice(0, 5) || '—'

export default function DeliverySlotsPage({ user }: { user: User }) {
  const client = useQueryClient()
  const [branchId, setBranchId] = useState('')
  const [search, setSearch] = useState('')
  const [editing, setEditing] = useState<Slot | null>(null)
  const [showForm, setShowForm] = useState(false)
  const [form, setForm] = useState<SlotForm>(emptyForm)
  const [formError, setFormError] = useState('')
  const [notice, setNotice] = useState('')
  const branches = useQuery({ queryKey: ['delivery-slot-branches'], queryFn: () => adminApi.branches.list() as Promise<Branch[]> })
  useEffect(() => {
    if (!branchId && branches.data?.length) setBranchId(String(branches.data.find(b => b.status === 'ACTIVE')?.id ?? branches.data[0].id))
  }, [branches.data, branchId])
  const slots = useQuery({ queryKey: ['delivery-slots', branchId], queryFn: () => adminApi.branches.slots(Number(branchId)) as Promise<Slot[]>, enabled: Boolean(branchId) })
  const invalidate = () => client.invalidateQueries({ queryKey: ['delivery-slots', branchId] })
  const save = useMutation({
    mutationFn: (body: SlotForm) => editing
      ? adminApi.branches.updateSlot(editing.id, { ...body, branchId: Number(branchId) })
      : adminApi.branches.createSlot({ ...body, branchId: Number(branchId) }),
    onSuccess: () => { setEditing(null); setShowForm(false); setForm(emptyForm); setFormError(''); setNotice(editing ? 'Delivery slot updated.' : 'Delivery slot created.'); void invalidate() },
    onError: e => setFormError(message(e)),
  })
  const deactivate = useMutation({
    mutationFn: (id: number) => adminApi.branches.deactivateSlot(id),
    onSuccess: () => { setNotice('Delivery slot deactivated.'); void invalidate() },
    onError: e => setNotice(message(e)),
  })
  const rows = useMemo(() => (slots.data || []).filter(s => [s.name, s.status, String(s.id)].some(v => v.toLowerCase().includes(search.toLowerCase()))), [slots.data, search])
  const activeCount = (slots.data || []).filter(s => s.status === 'ACTIVE').length
  const canManage = user.roles?.some(r => ['OWNER', 'ROLE_OWNER', 'ADMIN', 'ROLE_ADMIN', 'BRANCH_MANAGER', 'ROLE_BRANCH_MANAGER'].includes(r)) ?? false

  function openCreate() { setEditing(null); setShowForm(true); setForm(emptyForm); setFormError(''); setNotice('') }
  function openEdit(slot: Slot) {
    setEditing(slot)
    setShowForm(true)
    setForm({ name: slot.name, startTime: time(slot.startTime), endTime: time(slot.endTime), cutoffTime: time(slot.cutoffTime), cutoffDaysBefore: slot.cutoffDaysBefore })
    setFormError('')
    setNotice('')
  }
  function submit() {
    if (!branchId) return setFormError('Select a branch first.')
    if (!form.name.trim()) return setFormError('Slot name is required.')
    if (!(form.startTime < form.endTime)) return setFormError('End time must be later than start time.')
    if (!form.cutoffTime) return setFormError('Cutoff time is required.')
    save.mutate(form)
  }

  return <div className="delivery-slots-page">
    <div className="delivery-slots-heading">
      <div><div className="eyebrow dashboard-eyebrow"><span className="pulse-dot" /> BRANCH CONFIGURATION</div><h1>Delivery slots<span className="heading-period">.</span></h1><p>Configure customer delivery windows and order cut-off rules for each branch.</p></div>
      <div className="delivery-slots-actions"><span className="module-live"><span className={'status-pulse ' + (slots.isError ? 'error' : '')}/>{slots.isError ? 'API UNAVAILABLE' : slots.isLoading ? 'CONNECTING' : 'LIVE BACKEND'}</span><button className="outline-button" onClick={() => { void branches.refetch(); void slots.refetch() }}><RefreshCw size={14}/> Refresh</button><button className="sign-in-button" disabled={!canManage || !branchId} onClick={openCreate}><Plus size={15}/> CREATE SLOT</button></div>
    </div>
    <div className="delivery-slots-metrics">
      <article><span>ALL SLOTS</span><strong>{slots.data?.length ?? '—'}</strong><small>Configured for selected branch</small></article>
      <article><span>ACTIVE SLOTS</span><strong>{slots.data ? activeCount : '—'}</strong><small>Available to customer checkout</small></article>
      <article><span>BRANCH</span><strong>{branches.data?.find(b => String(b.id) === branchId)?.code || '—'}</strong><small>{branches.data?.find(b => String(b.id) === branchId)?.name || 'Select a branch'}</small></article>
    </div>
    <section className="panel delivery-slots-panel">
      <div className="delivery-slots-toolbar"><div><span className="panel-kicker">DELIVERY CONFIGURATION</span><h2>Branch delivery windows</h2></div><div className="delivery-slots-filters">
        <label><span>BRANCH</span><select value={branchId} onChange={e => { setBranchId(e.target.value); setNotice('') }} disabled={branches.isLoading || !branches.data?.length}><option value="">Select branch</option>{branches.data?.map(b => <option key={b.id} value={b.id}>{b.code} — {b.name}{b.status !== 'ACTIVE' ? ' (inactive)' : ''}</option>)}</select></label>
        <div className="delivery-slots-search"><Search size={15}/><input value={search} onChange={e => setSearch(e.target.value)} placeholder="Search slots…"/></div>
      </div></div>
      {branches.isLoading ? <div className="module-loading"><LoaderCircle className="spin"/> Loading branches…</div> : branches.isError ? <div className="module-error"><AlertTriangle size={18}/><span>{message(branches.error)}</span></div> : !branchId ? <div className="module-empty"><strong>No branch available</strong><span>Create or activate a branch before configuring delivery slots.</span></div> : slots.isLoading ? <div className="module-loading"><LoaderCircle className="spin"/> Loading delivery slots…</div> : slots.isError ? <div className="module-error"><AlertTriangle size={18}/><span>{message(slots.error)}</span><button className="outline-button" onClick={() => void slots.refetch()}>Retry</button></div> : rows.length === 0 ? <div className="module-empty"><div className="empty-icon"><Clock3 size={22}/></div><strong>No delivery slots configured</strong><span>Create an active morning/evening slot. Only ACTIVE slots are offered during customer checkout.</span></div> : <div className="table-scroll"><table className="data-table"><thead><tr><th>SLOT</th><th>DELIVERY WINDOW</th><th>ORDER CUTOFF</th><th>CUTOFF DAYS</th><th>STATUS</th><th>ACTIONS</th></tr></thead><tbody>{rows.map(slot => <tr key={slot.id}><td><strong>{slot.name}</strong><small className="delivery-slot-id">ID {slot.id}</small></td><td><strong>{time(slot.startTime)} – {time(slot.endTime)}</strong></td><td>{time(slot.cutoffTime)}</td><td>{slot.cutoffDaysBefore}</td><td><span className={'delivery-slot-status ' + (slot.status === 'ACTIVE' ? 'active' : 'inactive')}>{slot.status}</span></td><td><div className="delivery-slot-row-actions"><button className="row-action" title="Edit slot" onClick={() => openEdit(slot)}><Pencil size={14}/></button>{slot.status === 'ACTIVE' && <button className="row-action danger" title="Deactivate slot" disabled={deactivate.isPending} onClick={() => { if (window.confirm('Deactivate this slot? It will no longer be available for new customer orders.')) deactivate.mutate(slot.id) }}><Trash2 size={14}/></button>}</div></td></tr>)}</tbody></table></div>}
      {notice && <div className="delivery-slots-notice">{notice}</div>}
      <div className="table-footer"><span>{rows.length} slots shown</span><span>Only ACTIVE slots are returned by customer delivery options.</span></div>
    </section>
    {showForm && <div className="drawer-backdrop" onClick={() => { if (!save.isPending) { setEditing(null); setShowForm(false); setFormError('') } }}><aside className="detail-drawer delivery-slot-drawer" onClick={e => e.stopPropagation()}><div className="drawer-header"><div><span className="panel-kicker">{editing ? 'EDIT DELIVERY WINDOW' : 'NEW DELIVERY WINDOW'}</span><h2>{editing ? 'Update slot' : 'Create slot'}</h2></div><button className="icon-button" onClick={() => { setEditing(null); setShowForm(false); setFormError('') }}><X size={18}/></button></div>
      <div className="delivery-slot-form"><label>Slot name<input value={form.name} placeholder="Morning delivery" onChange={e => setForm(v => ({...v,name:e.target.value}))}/></label><div className="delivery-slot-form-row"><label>Start time<input type="time" value={form.startTime} onChange={e => setForm(v => ({...v,startTime:e.target.value}))}/></label><label>End time<input type="time" value={form.endTime} onChange={e => setForm(v => ({...v,endTime:e.target.value}))}/></label></div><div className="delivery-slot-form-row"><label>Order cutoff time<input type="time" value={form.cutoffTime} onChange={e => setForm(v => ({...v,cutoffTime:e.target.value}))}/></label><label>Cutoff days before<select value={form.cutoffDaysBefore} onChange={e => setForm(v => ({...v,cutoffDaysBefore:Number(e.target.value)}))}><option value={0}>Same day (0)</option><option value={1}>One day before (1)</option></select></label></div><p>Customers can select this window only when its status is ACTIVE. Cutoff rules are validated again by the backend at checkout.</p></div>
      {formError && <div className="partners-form-error">{formError}</div>}<div className="delivery-slot-drawer-actions"><button className="outline-button" disabled={save.isPending} onClick={() => { setEditing(null); setShowForm(false); setFormError('') }}>Cancel</button><button className="sign-in-button" disabled={save.isPending} onClick={submit}>{save.isPending ? <LoaderCircle className="spin" size={14}/> : <Plus size={14}/>} SAVE SLOT</button></div></aside></div>}
  </div>
}
