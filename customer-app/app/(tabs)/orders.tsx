import React from 'react';
import {ActivityIndicator,Alert,RefreshControl,ScrollView,StyleSheet,Text,View} from 'react-native';
import {useFocusEffect} from 'expo-router';
import {api,errorMessage} from '../../lib/api';

type Order={id:number;orderNo:string;deliveryDate:string;status:string;paymentStatus:string;paymentMode:string;subtotal:number|string;taxAmount:number|string;deliveryFee:number|string;totalAmount:number|string;addressSnapshot:string;items:{id:number;productNameSnapshot:string;quantity:number|string;unitPrice:number|string;lineTotal:number|string;deliveredQty:number|string}[]};
const c={bg:'#071d18',ink:'#f1fff7',green:'#a7edc6',muted:'#b7cfc1',white:'rgba(255,255,255,0.10)',line:'rgba(255,255,255,0.16)'};
export default function Orders(){
 const [items,setItems]=React.useState<Order[]>([]);const [loading,setLoading]=React.useState(true);const [refreshing,setRefreshing]=React.useState(false);const [error,setError]=React.useState('');
 const load=React.useCallback(async()=>{setError('');try{const r=await api.get('/customer/orders');if(!Array.isArray(r.data))throw new Error('Unexpected orders response.');setItems(r.data);}catch(e){setError(errorMessage(e));}finally{setLoading(false);setRefreshing(false);}},[]);
 useFocusEffect(React.useCallback(()=>{void load();},[load]));
 const cancel=(id:number)=>Alert.alert('Cancel this order?','Cancellation is subject to the delivery slot cutoff.',[{text:'Keep order',style:'cancel'},{text:'Cancel order',style:'destructive',onPress:()=>void api.post('/customer/orders/'+id+'/cancel',{reason:'Cancelled by customer'}).then(()=>load()).catch(e=>Alert.alert('Unable to cancel',errorMessage(e)))}]);
 return <ScrollView style={s.page} contentContainerStyle={s.content} refreshControl={<RefreshControl refreshing={refreshing} onRefresh={()=>{setRefreshing(true);void load();}}/>}>
  <Text style={s.eyebrow}>ORDER HISTORY</Text><Text style={s.heading}>Your orders</Text><Text style={s.sub}>Track scheduled deliveries and review previous orders.</Text>
  {loading?<ActivityIndicator size="large" color={c.green}/>:null}
  {error?<View style={s.card}><Text style={s.error}>{error}</Text><Text onPress={()=>{setLoading(true);void load();}} style={s.link}>Try again</Text></View>:null}
  {!loading&&!error&&!items.length?<View style={s.card}><Text style={s.cardTitle}>No orders yet</Text><Text style={s.sub}>Your placed orders will appear here.</Text></View>:null}
  {items.map(o=><View key={o.id} style={s.card}>
   <View style={s.top}><Text style={s.cardTitle}>{o.orderNo}</Text><Text style={[s.status,o.status==='DELIVERED'?s.done:o.status==='CANCELLED'?s.cancelled:s.pending]}>{o.status.replace(/_/g,' ')}</Text></View>
   <Text style={s.sub}>Delivery: {o.deliveryDate} • {o.paymentMode} / {o.paymentStatus}</Text>
   {o.items?.map(i=><View key={i.id} style={s.item}><Text style={s.itemName}>{i.productNameSnapshot}</Text><Text style={s.sub}>Qty {i.quantity} • ₹{Number(i.lineTotal).toFixed(2)}</Text></View>)}
   <View style={s.totalRow}><Text style={s.label}>Order total</Text><Text style={s.total}>₹{Number(o.totalAmount).toFixed(2)}</Text></View>
   <Text style={s.sub}>{o.addressSnapshot}</Text>
   {o.status==='SCHEDULED'?<Text onPress={()=>cancel(o.id)} style={s.cancelAction}>Cancel order</Text>:null}
  </View>)}
 </ScrollView>;
}
const s=StyleSheet.create({page:{flex:1,backgroundColor:c.bg},content:{padding:22,paddingTop:58,paddingBottom:44,gap:14},eyebrow:{fontSize:11,fontWeight:'800',letterSpacing:2,color:c.green},heading:{fontSize:32,fontWeight:'800',color:c.ink},sub:{fontSize:13,color:c.muted,lineHeight:19},card:{backgroundColor:c.white,borderRadius:20,padding:18,borderWidth:1,borderColor:c.line,gap:10,elevation:2},top:{flexDirection:'row',justifyContent:'space-between',alignItems:'center',gap:8,flexWrap:'wrap'},cardTitle:{fontSize:17,fontWeight:'800',color:c.ink},status:{fontSize:10,fontWeight:'900',paddingHorizontal:9,paddingVertical:6,borderRadius:10,overflow:'hidden'},done:{backgroundColor:'#e2f3e8',color:'#176b46'},cancelled:{backgroundColor:'#fbe8e8',color:'#a33'},pending:{backgroundColor:'#fff3dc',color:'#94610b'},item:{borderTopWidth:1,borderTopColor:c.line,paddingTop:9,gap:3},itemName:{fontSize:13,fontWeight:'700',color:c.ink},totalRow:{flexDirection:'row',justifyContent:'space-between',alignItems:'center',paddingTop:8},label:{fontSize:13,fontWeight:'700',color:c.muted},total:{fontSize:18,fontWeight:'900',color:c.ink},cancelAction:{color:'#a33',fontWeight:'800',paddingTop:5},error:{color:'#a33',fontWeight:'700'},link:{color:c.green,fontWeight:'800'}});
