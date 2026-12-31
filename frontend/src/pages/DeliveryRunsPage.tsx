import { useEffect, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CircleAlert, LoaderCircle, RefreshCw, Truck, Wallet, X, CalendarDays, UserRound, PackageCheck } from 'lucide-react'
import { adminApi } from '../lib/adminApi'
import type { User } from '../lib/auth'

type Branch = { id:number; code?:string; name:string; status:string }
type Slot = { id:number; branchId:number; name:string; startTime:string; endTime:string; status:string }
type Area = { id:number; name:string; branchId:number; status:string }
type Partner = { userId:number; fullName:string; phone:string; branchId:number; branchName?:string; partnerStatus:string; accountStatus:string; areas?:Area[] }
type PageData<T> = { content?:T[]; totalElements?:number }
type Stop = { id:number; orderId:number; orderNo:string; sequenceNo:number; status:string; proofType:string|null; addressSnapshot:string; orderTotal:number; paymentMode:string; deliveredAt:string|null; failureReasonId:number|null; failureNote:string|null }
type Run = { id:number; runNo:string; branchId:number; deliveryAreaId:number|null; deliveryDate:string; slotId:number; deliveryPartnerId:number|null; status:string; cashExpected:number; cashDeposited:number|null; cashVariance:number|null; stops:Stop[] }
type Pick = { variantId:number; sku:string; productName:string; totalQty:number }
const money=(v:number|null|undefined)=>new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR'}).format(v||0)
const today=()=>{const d=new Date();return [d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-')}
const errorText=(e:unknown)=>(e as {response?:{data?:{message?:string;detail?:string}}})?.response?.data?.message||(e as {response?:{data?:{detail?:string}}})?.response?.data?.detail||(e instanceof Error?e.message:'The request failed. Check the backend response and try again.')
const time=(v?:string)=>v?.slice(0,5)||'—'

export default function DeliveryRunsPage({user}:{user:User}) {
 const client=useQueryClient()
 const [branchId,setBranchId]=useState('')
 const [date,setDate]=useState(today())
 const [slotId,setSlotId]=useState('')
 const [partnerId,setPartnerId]=useState('')
 const [cash,setCash]=useState('')
 const [selectedId,setSelectedId]=useState<number|null>(null)
 const [error,setError]=useState('')
 const [notice,setNotice]=useState('')
 const normalizedRoles=user.roles?.map(r=>r.replace(/^ROLE_/,''))||[]
 const canManage=user.permissions?.includes('DELIVERY_MANAGE')||normalizedRoles.some(r=>['OWNER','ADMIN','BRANCH_MANAGER'].includes(r))
 const branches=useQuery({queryKey:['delivery-run-branches'],queryFn:()=>adminApi.branches.list() as Promise<Branch[]>})
 useEffect(()=>{if(!branchId&&branches.data?.length){const active=branches.data.find(b=>b.status==='ACTIVE');if(active)setBranchId(String(active.id))}},[branches.data,branchId])
 const slots=useQuery({queryKey:['delivery-run-slots',branchId],enabled:Boolean(branchId),queryFn:()=>adminApi.branches.slots(Number(branchId)) as Promise<Slot[]>})
 const areas=useQuery({queryKey:['delivery-run-areas',branchId],enabled:Boolean(branchId),queryFn:()=>adminApi.branches.areas(Number(branchId)) as Promise<Area[]>})
 const partnerQuery=useQuery({queryKey:['delivery-run-partners',branchId],enabled:Boolean(branchId),queryFn:()=>adminApi.deliveryPartners.list({branchId:Number(branchId),status:'ACTIVE',page:0,size:100}) as Promise<PageData<Partner>>})
 const partners=(partnerQuery.data?.content||[]).filter(p=>p.partnerStatus==='ACTIVE'&&p.accountStatus==='ACTIVE')
 const activeSlots=(slots.data||[]).filter(s=>s.status==='ACTIVE')
 const runs=useQuery({queryKey:['admin-delivery-runs',branchId,date],enabled:Boolean(branchId&&date),queryFn:async()=>await adminApi.deliveries.listRuns(Number(branchId),date) as Run[]})
 const detail=useQuery({queryKey:['admin-delivery-run',selectedId],enabled:selectedId!==null,queryFn:async()=>await adminApi.deliveries.getRun(selectedId!) as Run})
 const pick=useQuery({queryKey:['admin-delivery-pick-list',selectedId],enabled:selectedId!==null,queryFn:async()=>await adminApi.deliveries.pickList(selectedId!) as Pick[]})
 const refresh=()=>{void client.invalidateQueries({queryKey:['admin-delivery-runs',branchId,date]});void client.invalidateQueries({queryKey:['admin-delivery-run',selectedId]});void client.invalidateQueries({queryKey:['admin-delivery-pick-list',selectedId]})}
 const generate=useMutation({mutationFn:()=>adminApi.deliveries.generateRuns({branchId:Number(branchId),deliveryDate:date,slotId:Number(slotId)}),onSuccess:()=>{setError('');setNotice('Run generation request completed. Refreshing the schedule. If no runs appear, check that scheduled orders exist for this branch, date and slot.');refresh()},onError:e=>setError(errorText(e))})
 const assign=useMutation({mutationFn:()=>adminApi.deliveries.assignPartner(selectedId!,Number(partnerId)),onSuccess:()=>{setError('');setNotice('Delivery partner assigned successfully.');setPartnerId('');refresh()},onError:e=>setError(errorText(e))})
 const dispatch=useMutation({mutationFn:()=>adminApi.deliveries.dispatch(selectedId!),onSuccess:()=>{setNotice('Run dispatched to the delivery partner.');refresh()},onError:e=>setError(errorText(e))})
 const close=useMutation({mutationFn:()=>adminApi.deliveries.close(selectedId!,Number(cash)),onSuccess:()=>{setError('');setCash('');setNotice('Run closed and COD reconciliation saved.');refresh()},onError:e=>setError(errorText(e))})
 const run=detail.data
 const busy=generate.isPending||assign.isPending||dispatch.isPending||close.isPending
 const slotName=(id:number)=>{const s=slots.data?.find(x=>x.id===id);return s? s.name+' · '+time(s.startTime)+'–'+time(s.endTime):'Slot #'+id}
 const areaName=(id:number|null)=>id===null?'All delivery areas':areas.data?.find(a=>a.id===id)?.name||'Area #'+id
 const partnerName=(id:number|null)=>id===null?'Unassigned':partners.find(p=>p.userId===id)?.fullName||'Partner #'+id
 const eligibleForAssign=Boolean(run&&run.deliveryPartnerId===null&&['PLANNED','ASSIGNED'].includes(run.status))
 const noEligibleOrders=!runs.isLoading&&!runs.isError&&Boolean(branchId)&&!runs.data?.length
 const runRows=runs.data||[]
 const assignedRuns=runRows.filter(r=>r.status==='ASSIGNED').length
 const loadedRuns=runRows.filter(r=>r.status==='LOADED').length
 const activeRuns=runRows.filter(r=>r.status==='IN_PROGRESS').length
 return <div className="module-page">
  <div className="module-heading"><div><div className="eyebrow dashboard-eyebrow"><span className="pulse-dot"/> LAST-MILE OPERATIONS</div><h1>Delivery runs<span className="heading-period">.</span></h1><p>Schedule orders into delivery runs, assign an active partner, dispatch and reconcile COD.</p></div><div className="module-heading-actions"><div className="module-live"><span className="status-pulse"/> LIVE BACKEND</div><button className="outline-button" disabled={!branchId||runs.isFetching} onClick={()=>void runs.refetch()}><RefreshCw size={14}/> Refresh</button></div></div>
  <div className="delivery-overview-grid"><article><span className="delivery-overview-icon"><Truck size={17}/></span><div><small>TOTAL RUNS</small><strong>{runRows.length}</strong><em>Selected date</em></div></article><article><span className="delivery-overview-icon waiting"><UserRound size={17}/></span><div><small>AWAITING DISPATCH</small><strong>{assignedRuns}</strong><em>Partner assigned</em></div></article><article><span className="delivery-overview-icon loaded"><PackageCheck size={17}/></span><div><small>DISPATCHED</small><strong>{loadedRuns}</strong><em>Ready for delivery</em></div></article><article><span className="delivery-overview-icon active"><Wallet size={17}/></span><div><small>IN PROGRESS</small><strong>{activeRuns}</strong><em>Partner on route</em></div></article></div>
  <section className="panel module-table-panel"><div className="module-toolbar"><div><span className="panel-kicker">DELIVERY SCHEDULER</span><h2>Build the daily delivery plan</h2></div></div>
   <div className="module-filters">
    <label>Branch<select className="module-date-filter" value={branchId} onChange={e=>{setBranchId(e.target.value);setSlotId('');setNotice('');setError('')}}><option value="">Select branch</option>{(branches.data||[]).filter(b=>b.status==='ACTIVE').map(b=><option key={b.id} value={b.id}>{b.name}{b.code?' · '+b.code:''}</option>)}</select></label>
    <label>Delivery date<input className="module-date-filter" type="date" value={date} onChange={e=>{setDate(e.target.value);setNotice('')}}/></label>
    <label>Delivery slot<select className="module-date-filter" value={slotId} onChange={e=>setSlotId(e.target.value)} disabled={!branchId||slots.isLoading}><option value="">Select active slot</option>{activeSlots.map(s=><option key={s.id} value={s.id}>{s.name} ({time(s.startTime)}–{time(s.endTime)})</option>)}</select></label>
    {canManage&&<button className="sign-in-button" disabled={!branchId||!slotId||busy||generate.isPending} onClick={()=>{setError('');setNotice('');generate.mutate()}}>{generate.isPending?<LoaderCircle className="spin" size={15}/>:<CalendarDays size={15}/>} Generate delivery runs</button>}
   </div>
   {branches.isError&&<div className="inline-action-error">Could not load branches: {errorText(branches.error)}</div>}
   {slots.isError&&<div className="inline-action-error">Could not load delivery slots: {errorText(slots.error)}</div>}
   {notice&&<div className="delivery-slots-notice">{notice}</div>}
   {error&&<div className="inline-action-error">{error}</div>}
   {runs.isLoading?<div className="module-loading"><LoaderCircle className="spin"/> Loading delivery schedule…</div>:runs.isError?<div className="module-error"><CircleAlert/><span>{errorText(runs.error)}</span><button className="outline-button" onClick={()=>void runs.refetch()}>Retry</button></div>:!branchId?<div className="module-empty"><Truck size={22}/><strong>Select a branch</strong><span>Choose the branch to view its delivery schedule.</span></div>:noEligibleOrders?<div className="module-empty"><Truck size={22}/><strong>No delivery runs for this date</strong><span>Choose an active slot and generate runs. Orders must already be scheduled for the selected branch, date and slot.</span></div>:<div className="table-scroll"><table className="data-table"><thead><tr><th>RUN</th><th>AREA</th><th>SLOT</th><th>DELIVERY PARTNER</th><th>STOPS</th><th>STATUS</th><th>COD EXPECTED</th><th/></tr></thead><tbody>{(runs.data||[]).map(r=><tr key={r.id}><td><strong>{r.runNo}</strong><small>#{r.id}</small></td><td>{areaName(r.deliveryAreaId)}</td><td>{slotName(r.slotId)}</td><td>{partnerName(r.deliveryPartnerId)}</td><td>{r.stops?.length??0}</td><td><span className={'status-pill '+r.status.toLowerCase()}>{r.status.replaceAll('_',' ')}</span></td><td>{money(r.cashExpected)}</td><td><button className="row-action" onClick={()=>{setError('');setNotice('');setSelectedId(r.id);setCash('');setPartnerId('')}}>Manage</button></td></tr>)}</tbody></table></div>}
   <div className="table-footer"><span>{runs.data?.length??0} runs · {partners.length} active delivery partners</span><span>Orders are grouped by their delivery area and selected slot.</span></div>
  </section>
  {selectedId!==null&&<div className="drawer-backdrop" onClick={()=>setSelectedId(null)}><aside className="detail-drawer" onClick={e=>e.stopPropagation()}><div className="drawer-header"><div><span className="panel-kicker">DELIVERY RUN</span><h2>{run?.runNo||'Loading run…'}</h2></div><button className="icon-button" onClick={()=>setSelectedId(null)}><X size={19}/></button></div>
   {detail.isLoading?<div className="module-loading"><LoaderCircle className="spin"/> Loading run…</div>:detail.isError?<div className="module-error">{errorText(detail.error)}</div>:run&&<>
    <div className="drawer-status-row"><span className={'status-pill '+run.status.toLowerCase()}>{run.status.replaceAll('_',' ')}</span><strong>{money(run.cashExpected)}</strong></div>
    <div className="detail-grid"><div><small>BRANCH</small><strong>{branches.data?.find(b=>b.id===run.branchId)?.name||'Branch #'+run.branchId}</strong></div><div><small>DELIVERY DATE</small><strong>{run.deliveryDate}</strong></div><div><small>DELIVERY SLOT</small><strong>{slotName(run.slotId)}</strong></div><div><small>DELIVERY AREA</small><strong>{areaName(run.deliveryAreaId)}</strong></div><div><small>DELIVERY PARTNER</small><strong>{partnerName(run.deliveryPartnerId)}</strong></div><div><small>STOP COUNT</small><strong>{run.stops?.length??0}</strong></div></div>
    <div className="module-metrics"><div className="module-metric"><span>COD EXPECTED</span><strong>{money(run.cashExpected)}</strong></div><div className="module-metric"><span>DEPOSITED</span><strong>{run.cashDeposited===null?'Pending':money(run.cashDeposited)}</strong></div><div className="module-metric"><span>VARIANCE</span><strong>{run.cashVariance===null?'—':money(run.cashVariance)}</strong></div></div>
    <div className="drawer-section"><span className="panel-kicker">PICK LIST</span>{pick.isLoading?<div className="history-empty">Loading pick list…</div>:pick.isError?<div className="history-empty">{errorText(pick.error)}</div>:pick.data?.length?<div className="drawer-items">{pick.data.map(x=><div className="drawer-item" key={x.variantId}><div><strong>{x.productName}</strong><small>{x.sku}</small></div><strong>{x.totalQty}</strong></div>)}</div>:<div className="history-empty">No pick-list items returned.</div>}</div>
    <div className="drawer-section"><span className="panel-kicker">DELIVERY STOPS · {run.stops?.length??0}</span>{run.stops?.length?<div className="history-list">{run.stops.map(s=><div className="history-item" key={s.id}><span className="history-node"/><div><strong>Stop {s.sequenceNo} · {s.orderNo}</strong><small>{s.status.replaceAll('_',' ')} · {money(s.orderTotal)} · {s.paymentMode}</small><small>{s.addressSnapshot}</small>{s.failureNote&&<small>Failure: {s.failureNote}</small>}</div></div>)}</div>:<div className="history-empty">No orders are attached to this run.</div>}</div>
    {canManage&&<div className="drawer-section"><span className="panel-kicker">RUN ACTIONS</span>
      {eligibleForAssign&&<><label>Assign delivery partner<select className="reason-input" value={partnerId} onChange={e=>setPartnerId(e.target.value)}><option value="">Choose active partner</option>{partners.filter(p=>p.branchId===run.branchId).map(p=><option key={p.userId} value={p.userId}>{p.fullName} · {p.phone}{p.areas?.length?' · '+p.areas.map(a=>a.name).join(', '):''}</option>)}</select></label>{partnerQuery.isError&&<div className="inline-action-error">Could not load partners: {errorText(partnerQuery.error)}</div>}{partners.filter(p=>p.branchId===run.branchId).length===0&&<div className="history-empty">No active, activated delivery partners are available for this branch. Check Delivery partners and account activation.</div>}<button className="sign-in-button" disabled={!partnerId||busy} onClick={()=>{setError('');assign.mutate()}}>{assign.isPending?<LoaderCircle className="spin" size={14}/>:<UserRound size={14}/>} Assign partner</button></>}
      {run.status==='ASSIGNED'&&<div className="delivery-dispatch-card"><div><PackageCheck size={19}/><strong>Ready for dispatch</strong><span>Partner assigned. Confirm picking and load the vehicle to release this run.</span></div><button className="delivery-action-primary" disabled={busy} onClick={()=>{setError('');dispatch.mutate()}}>{dispatch.isPending?<LoaderCircle className="spin" size={15}/>:<Truck size={15}/>} Load & dispatch run</button></div>}
      {run.status==='LOADED'&&<div className="delivery-dispatched-note"><PackageCheck size={16}/> Dispatched successfully. The delivery partner can now start this run.</div>}
      {run.status==='IN_PROGRESS'&&<><label>Cash deposited (₹)<input className="reason-input" type="number" min="0" step="0.01" value={cash} onChange={e=>setCash(e.target.value)} placeholder="Actual cash handed to admin"/></label><p className="scope-note">Expected COD: {money(run.cashExpected)} · Variance is calculated by the backend.</p><button className="sign-in-button" disabled={cash===''||Number(cash)<0||busy} onClick={()=>{setError('');close.mutate()}}><Wallet size={15}/> Close run & reconcile cash</button></>}
      {!eligibleForAssign&&run.status!=='LOADED'&&run.status!=='IN_PROGRESS'&&<p className="scope-note">No admin action is available for this run status. Current status: {run.status.replaceAll('_',' ')}.</p>}
    </div>}
    <div className="table-footer">A run can be dispatched only after the backend confirms its assignment and pick/stock checks.</div>
   </>}
   {error&&<div className="inline-action-error">{error}</div>}
  </aside></div>}
 </div>
}
