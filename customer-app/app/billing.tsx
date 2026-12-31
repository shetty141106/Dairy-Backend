import React from 'react';
import {ActivityIndicator} from 'react-native';
import {useFocusEffect} from 'expo-router';
import {Page, Card, Line, Button} from '../components/Screen';
import {api, errorMessage} from '../lib/api';

type Wallet = {balance?: number|string; outstandingDues?: number|string; walletCredit?: number|string};
type Transaction = {id:number; entryType:string; amount:number|string; description?:string; createdAt?:string};
type Invoice = {id:number; invoiceNo?:string; status:string; periodFrom?:string; periodTo?:string; subtotal?:number|string; taxAmount?:number|string; totalAmount?:number|string; dueDate?:string; items?:{id:number;description:string;quantity:number|string;rate:number|string;taxAmount:number|string;lineTotal:number|string}[]};

const money=(v?:number|string)=>'₹'+Number(v??0).toFixed(2);
const date=(v?:string)=>v?new Date(v).toLocaleString(): 'Date unavailable';

export default function Billing(){
  const [wallet,setWallet]=React.useState<Wallet|null>(null);
  const [transactions,setTransactions]=React.useState<Transaction[]>([]);
  const [invoices,setInvoices]=React.useState<Invoice[]>([]);
  const [loading,setLoading]=React.useState(true);
  const [error,setError]=React.useState('');

  const load=React.useCallback(async()=>{
    setLoading(true);setError('');
    try{
      const [w,t,i]=await Promise.all([
        api.get<Wallet>('/customer/wallet'),
        api.get<Transaction[]>('/customer/transactions'),
        api.get<Invoice[]>('/customer/invoices'),
      ]);
      setWallet(w.data);
      setTransactions(Array.isArray(t.data)?t.data:[]);
      setInvoices(Array.isArray(i.data)?i.data:[]);
    }catch(e){setError(errorMessage(e));}
    finally{setLoading(false);}
  },[]);
  useFocusEffect(React.useCallback(()=>{void load();},[load]));

  return <Page title="Wallet & invoices">
    {loading&&!wallet?<ActivityIndicator/>:null}
    {error?<Card><Line>{error}</Line><Button title="Try again" onPress={()=>void load()}/></Card>:null}
    {wallet?<Card>
      <Line>Account balance</Line>
      <Line>{money(wallet.balance)}</Line>
      <Line>Outstanding dues: {money(wallet.outstandingDues)}</Line>
      <Line>Wallet credit: {money(wallet.walletCredit)}</Line>
      <Line>Positive balance means amount due; negative balance means customer credit.</Line>
    </Card>:null}
    <Line>Recent ledger activity</Line>
    {transactions.length?transactions.map(x=><Card key={x.id}>
      <Line>{(x.entryType||'TRANSACTION').replace(/_/g,' ')}</Line>
      <Line>{x.description||'Account transaction'}</Line>
      <Line>{money(x.amount)}</Line>
      <Line>{date(x.createdAt)}</Line>
    </Card>):!loading?<Card><Line>No wallet transactions yet.</Line></Card>:null}
    <Line>Invoices</Line>
    {invoices.length?invoices.map(x=><Card key={x.id}>
      <Line>{x.invoiceNo||'Invoice #'+x.id}</Line>
      <Line>Status: {x.status}</Line>
      <Line>Period: {x.periodFrom||'—'} to {x.periodTo||'—'}</Line>
      <Line>Total: {money(x.totalAmount)}</Line>
      <Line>Due date: {x.dueDate||'—'}</Line>
      {x.items?.length?x.items.map(item=><Line key={item.id}>{item.description} • {item.quantity} × {money(item.rate)} = {money(item.lineTotal)}</Line>):null}
    </Card>):!loading?<Card><Line>No invoices available yet.</Line></Card>:null}
    <Button title="Refresh billing" onPress={()=>void load()}/>
  </Page>;
}
