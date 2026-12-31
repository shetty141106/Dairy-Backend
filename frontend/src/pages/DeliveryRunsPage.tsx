import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CircleAlert, ClipboardList, LoaderCircle, RefreshCw, Truck, Wallet, X } from 'lucide-react'
import { adminApi } from '../lib/adminApi'
import type { User } from '../lib/auth'

type Stop = { id:number; orderId:number; orderNo:string; sequenceNo:number; status:string; proofType:string|null; addressSnapshot:string; orderTotal:number; paymentMode:string; deliveredAt:string|null; failureReasonId:number|null; failureNote:string|null }
type Run = { id:number; runNo:string; branchId:number; deliveryAreaId:number|null; deliveryDate:string; slotId:number; deliveryPartnerId:number|null; status:string; cashExpected:number; cashDeposited:number|null; cashVariance:number|null; stops:Stop[] }
type Pick = { variantId:number; sku:string; productName:string; totalQty:number }
const money=(v:number|null|undefined)=>new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR'}).format(v||0)
const today=()=>{const d=new Date();return [d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-')}
const errorText=(e:unknown)=>(e as {response?:{data?:{message?:string;detail?:string}}})?.response?.data?.message||(e as {response?:{data?:{detail?:string}}})?.response?.data?.detail||'The request failed. Check the backend response and try again.'

export default function DeliveryRunsPage({user}:{user:User}) {
 const client=useQueryClient()
 const [branchId,setBranchId]=useState('')
 const [date,setDate]=useState(today())
 const [slotId,setSlotId]=useState('')
 const [partnerId,setPartnerId]=useState('')
 const [cash,setCash]=useState('')
 const [selectedId,setSelectedId]=useState<number|null>(null)
 const [error,setError]=useState('')
 const canManage=user.permissions?.includes('DELIVERY_MANAGE')||user.roles?.some(r=>['OWNER','ADMIN','ROLE_OWNER','ROLE_ADMIN'].includes(r))
 const runs=useQuery({queryKey:['admin-delivery-runs',branchId,date],enabled:Boolean(branchId&&date),queryFn:async()=>await adminApi.deliveries.listRuns(Number(branchId),date) as Run[]})
 const detail=useQuery({queryKey:['admin-delivery-run',selectedId],enabled:selectedId!==null,queryFn:async()=>await adminApi.deliveries.getRun(selectedId!) as Run})
 const pick=useQuery({queryKey:['admin-delivery-pick-list',selectedId],enabled:selectedId!==null,queryFn:async()=>await adminApi.deliveries.pickList(selectedId!) as Pick[]})
 const refresh=()=>{void client.invalidateQueries({queryKey:['admin-delivery-runs',branchId,date]});void client.invalidateQueries({queryKey:['admin-delivery-run',selectedId]});void client.invalidateQueries({queryKey:['admin-delivery-pick-list',selectedId]})}
 const generate=useMutation({mutationFn:()=>adminApi.deliveries.generateRuns({branchId:Number(branchId),deliveryDate:date,slotId:Number(slotId)}),onSuccess:refresh,onError:e=>setError(errorText(e))})
 const assign=useMutation({mutationFn:()=>adminApi.deliveries.assignPartner(selectedId!,Number(partnerId)),onSuccess:refresh,onError:e=>setError(errorText(e))})
 const dispatch=useMutation({mutationFn:()=>adminApi.deliveries.dispatch(selectedId!),onSuccess:refresh,onError:e=>setError(errorText(e))})
 const close=useMutation({mutationFn:()=>adminApi.deliveries.close(selectedId!,Number(cash)),onSuccess:()=>{setError('');setCash('');refresh()},onError:e=>setError(errorText(e))})
 const run=detail.data
 const busy=generate.isPending||assign.isPending||dispatch.isPending||close.isPending
 return <div className="module-page">
  <div className="module-heading"><div><div className="eyebrow dashboard-eyebrow"><span className="pulse-dot"/> LAST-MILE OPERATIONS</div><h1>Delivery runs<span className="heading-period">.</span></h1><p>Generate routes, assign partners, dispatch runs and reconcile collected COD cash.</p></div><div className="module-heading-actions"><div className="module-live"><span className="status-pulse"/> LIVE BACKEND</div><button className="outline-button" disabled={!branchId} onClick={()=>void runs.refetch()}><RefreshCw size={14}/> Refresh</button></div></div>
  <section className="panel module-table-panel"><div className="module-toolbar"><div><span className="panel-kicker">RUN FILTERS</span><h2>Branch & delivery date</h2></div></div><div className="module-filters"><label>Branch ID<input className="module-date-filter" type="number" min="1" value={branchId} onChange={e=>setBranchId(e.target.value)} placeholder="Enter branch ID"/></label><label>Delivery date<input className="module-date-filter" type="date" value={date} onChange={e=>setDate(e.target.value)}/></label>{canManage&&<><label>Slot ID<input className="module-date-filter" type="number" min="1" value={slotId} onChange={e=>setSlotId(e.target.value)} placeholder="Slot ID"/></label><button className="sign-in-button" disabled={!branchId||!slotId||busy} onClick={()=>{setError('');generate.mutate()}}>{generate.isPending?<LoaderCircle className="spin" size={15}/>:<Truck size={15}/>} Generate runs</button></>}</div>
  {error&&<div className="inline-action-error">{error}</div>}
  {runs.isLoading?<div className="module-loading"><LoaderCircle className="spin"/> Loading delivery runs…</div>:runs.isError?<div className="module-error"><CircleAlert/><span>{errorText(runs.error)}</span><button className="outline-button" onClick={()=>void runs.refetch()}>Retry</button></div>:!branchId?<div className="module-empty"><Truck size={22}/><strong>Choose a branch</strong><span>Enter the branch ID and delivery date to load the authorized runs.</span></div>:!runs.data?.length?<div className="module-empty"><Truck size={22}/><strong>No delivery runs</strong><span>Generate runs for this branch, date and slot when orders are ready.</span></div>:<div className="table-scroll"><table className="data-table"><thead><tr><th>RUN</th><th>AREA</th><th>SLOT</th><th>PARTNER</th><th>STOPS</th><th>STATUS</th><th>COD EXPECTED</th><th/></tr></thead><tbody>{runs.data.map(r=><tr key={r.id}><td><strong>{r.runNo}</strong><small>#{r.id}</small></td><td>{r.deliveryAreaId??'—'}</td><td>#{r.slotId}</td><td>{r.deliveryPartnerId??'Unassigned'}</td><td>{r.stops?.length??0}</td><td><span className={'status-pill '+r.status.toLowerCase()}>{r.status.replaceAll('_',' ')}</span></td><td>{money(r.cashExpected)}</td><td><button className="row-action" onClick={()=>{setError('');setSelectedId(r.id);setCash('')}}>Open</button></td></tr>)}</tbody></table></div>}
  </section>
  {selectedId!==null&&<div className="drawer-backdrop" onClick={()=>setSelectedId(null)}><aside className="detail-drawer" onClick={e=>e.stopPropagation()}><div className="drawer-header"><div><span className="panel-kicker">DELIVERY RUN</span><h2>{run?.runNo||'Loading run…'}</h2></div><button className="icon-button" onClick={()=>setSelectedId(null)}><X size={19}/></button></div>
   {detail.isLoading?<div className="module-loading"><LoaderCircle className="spin"/> Loading run…</div>:detail.isError?<div className="module-error">{errorText(detail.error)}</div>:run&&<>
    <div className="module-metrics"><div className="module-metric"><span>STATUS</span><strong>{run.status}</strong></div><div className="module-metric"><span>STOPS</span><strong>{run.stops?.length??0}</strong></div><div className="module-metric"><span>COD EXPECTED</span><strong>{money(run.cashExpected)}</strong></div><div className="module-metric"><span>DEPOSITED</span><strong>{run.cashDeposited===null?'Pending':money(run.cashDeposited)}</strong></div></div>
    <div className="drawer-section"><span className="panel-kicker">PICK LIST</span>{pick.isLoading?<div className="history-empty">Loading pick list…</div>:pick.isError?<div className="history-empty">{errorText(pick.error)}</div>:<div className="drawer-items">{pick.data?.map(x=><div className="drawer-item" key={x.variantId}><div><strong>{x.productName}</strong><small>{x.sku} · Variant #{x.variantId}</small></div><strong>{x.totalQty}</strong></div>)}</div>}</div>
    <div className="drawer-section"><span className="panel-kicker">DELIVERY STOPS</span><div className="history-list">{run.stops?.map(s=><div className="history-item" key={s.id}><span className="history-node"/><div><strong>#{s.sequenceNo} · {s.orderNo} · {s.status}</strong><small>{s.addressSnapshot} · {money(s.orderTotal)} · {s.paymentMode}</small>{s.failureNote&&<small>Failure: {s.failureNote}</small>}</div></div>)}</div></div>
    {canManage&&<div className="drawer-section"><span className="panel-kicker">RUN ACTIONS</span>{run.status==='ASSIGNED'&&<><label>Delivery partner ID<input className="reason-input" type="number" min="1" value={partnerId} onChange={e=>setPartnerId(e.target.value)} placeholder="Partner user ID"/></label><button className="outline-button" disabled={!partnerId||busy} onClick={()=>{setError('');assign.mutate()}}>Assign partner</button></>}{run.status==='LOADED'&&<button className="outline-button" disabled={busy} onClick={()=>{setError('');dispatch.mutate()}}>Dispatch loaded run</button>}{run.status==='IN_PROGRESS'&&<><label>Cash deposited (₹)<input className="reason-input" type="number" min="0" step="0.01" value={cash} onChange={e=>setCash(e.target.value)} placeholder="Actual cash handed to admin"/></label><p className="scope-note">Expected COD: {money(run.cashExpected)} · Variance is calculated by the backend.</p><button className="sign-in-button" disabled={cash===''||Number(cash)<0||busy} onClick={()=>{setError('');close.mutate()}}><Wallet size={15}/> Close run & reconcile cash</button></>}</div>}
    <div className="table-footer">The backend rejects closure until every stop is resolved and required COD collections are recorded.</div>
   </>}
   {error&&<div className="inline-action-error">{error}</div>}
  </aside></div>}
 </div>
}
