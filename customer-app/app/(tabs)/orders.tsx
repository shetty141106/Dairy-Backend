import React from 'react';
import {ActivityIndicator,Alert,Pressable,RefreshControl,ScrollView,StyleSheet,Text,View} from 'react-native';
import {useFocusEffect} from 'expo-router';
import {api,errorMessage} from '../../lib/api';

type AddressSnapshot={label?:string;line1?:string;line2?:string;landmark?:string;city?:string;pincode?:string;contactName?:string;contactPhone?:string};
type Order={id:number;orderNo:string;deliveryDate:string;status:string;paymentStatus:string;paymentMode:string;subtotal:number|string;taxAmount:number|string;deliveryFee:number|string;discount:number|string;totalAmount:number|string;addressSnapshot:string;items:{id:number;productNameSnapshot:string;quantity:number|string;unitPrice:number|string;taxPercent:number|string;lineTotal:number|string;deliveredQty:number|string}[]};

const c={bg:'#f4f1e8',ink:'#173b2d',green:'#174d38',muted:'#718278',white:'rgba(255,255,255,0.88)',line:'rgba(23,77,56,0.13)',mint:'#e3f2e6'};
const money=(value:number|string|undefined|null)=>{const n=Number(value??0);return Number.isFinite(n)?n.toFixed(2):'0.00';};
const addressLines=(raw:string):string[]=>{
 if(!raw)return [];
 try{
  const a=JSON.parse(raw) as AddressSnapshot;
  if(a&&typeof a==='object'&&!Array.isArray(a)){
   return [a.line1,a.line2,a.landmark,a.city,a.pincode].filter((x):x is string=>Boolean(x&&x.trim()));
  }
 }catch{}
 return [raw];
};
const statusStyle=(status:string)=>status==='DELIVERED'?s.done:status==='CANCELLED'?s.cancelled:status==='FAILED'||status==='RETURNED'?s.failed:s.pending;

export default function Orders(){
 const [items,setItems]=React.useState<Order[]>([]);
 const [loading,setLoading]=React.useState(true);
 const [refreshing,setRefreshing]=React.useState(false);
 const [error,setError]=React.useState('');
 const [expanded,setExpanded]=React.useState<number|null>(null);
 const load=React.useCallback(async()=>{
  setError('');
  try{
   const r=await api.get('/customer/orders');
   if(!Array.isArray(r.data))throw new Error('Unexpected orders response.');
   setItems(r.data);
  }catch(e){setError(errorMessage(e));}
  finally{setLoading(false);setRefreshing(false);}
 },[]);
 useFocusEffect(React.useCallback(()=>{void load();},[load]));
 const cancel=(id:number)=>Alert.alert('Cancel this order?','Cancellation is subject to the delivery slot cutoff.',[
  {text:'Keep order',style:'cancel'},
  {text:'Cancel order',style:'destructive',onPress:()=>void api.post('/customer/orders/'+id+'/cancel',{reason:'Cancelled by customer'}).then(()=>load()).catch(e=>Alert.alert('Unable to cancel',errorMessage(e)))}
 ]);
 return <View style={s.root}>
  <View pointerEvents="none" style={s.glowTop}/>
  <View pointerEvents="none" style={s.glowBottom}/>
  <ScrollView style={s.scroll} contentContainerStyle={s.content} showsVerticalScrollIndicator={false}
   refreshControl={<RefreshControl refreshing={refreshing} tintColor={c.green} colors={[c.green]} onRefresh={()=>{setRefreshing(true);void load();}}/>}>
   <View style={s.header}>
    <Text style={s.eyebrow}>DAIRYOS  /  YOUR ACCOUNT</Text>
    <Text style={s.heading}>Your orders</Text>
    <Text style={s.sub}>Every delivery, neatly in one place.</Text>
    {!loading&&!error?<View style={s.countPill}><Text style={s.countText}>{items.length} {items.length===1?'ORDER':'ORDERS'}</Text></View>:null}
   </View>
   {loading?<View style={s.stateCard}><ActivityIndicator size="large" color={c.green}/><Text style={s.stateText}>Loading your orders…</Text></View>:null}
   {error?<View style={s.stateCard}><Text style={s.stateTitle}>Couldn't load orders</Text><Text style={s.sub}>{error}</Text><Pressable accessibilityRole="button" style={s.retry} onPress={()=>{setLoading(true);void load();}}><Text style={s.retryText}>Try again</Text></Pressable></View>:null}
   {!loading&&!error&&!items.length?<View style={s.stateCard}><Text style={s.emptyIcon}>🧾</Text><Text style={s.stateTitle}>No orders yet</Text><Text style={s.sub}>Your placed orders will appear here. Fresh favourites are just a shop away.</Text></View>:null}
   {items.map(o=>{
    const expandedOrder=expanded===o.id;
    const address=addressLines(o.addressSnapshot);
    return <View key={o.id} style={s.card}>
     <View style={s.cardTop}>
      <View style={s.orderIdentity}><Text style={s.orderLabel}>ORDER</Text><Text style={s.cardTitle} numberOfLines={1}>{o.orderNo||('ORD-'+o.id)}</Text></View>
      <Text style={[s.status,statusStyle(o.status)]}>{(o.status||'UNKNOWN').replace(/_/g,' ')}</Text>
     </View>
     <View style={s.metaRow}>
      <View style={s.metaBlock}><Text style={s.metaLabel}>DELIVERY DATE</Text><Text style={s.metaValue}>{o.deliveryDate||'—'}</Text></View>
      <View style={s.metaBlock}><Text style={s.metaLabel}>PAYMENT</Text><Text style={s.metaValue}>{(o.paymentMode||'—').replace(/_/g,' ')}</Text></View>
     </View>
     <View style={s.totalRow}><View><Text style={s.totalLabel}>TOTAL PAID / DUE</Text><Text style={s.total}>₹{money(o.totalAmount)}</Text></View><Text style={s.paymentState}>{(o.paymentStatus||'—').replace(/_/g,' ')}</Text></View>
     <Pressable accessibilityRole="button" accessibilityState={{expanded:expandedOrder}} onPress={()=>setExpanded(expandedOrder?null:o.id)} style={({pressed})=>[s.expandButton,pressed&&s.pressed]}>
      <Text style={s.expandText}>{expandedOrder?'Hide full bill':'View full bill & details'}</Text><Text style={s.expandIcon}>{expandedOrder?'−':'＋'}</Text>
     </Pressable>
     {expandedOrder?<View style={s.breakdown}>
      <Text style={s.sectionTitle}>ITEMS & PRICE BREAKDOWN</Text>
      {o.items?.length?o.items.map(i=><View key={i.id} style={s.item}>
       <View style={s.itemTop}><Text style={s.itemName}>{i.productNameSnapshot}</Text><Text style={s.itemAmount}>₹{money(i.lineTotal)}</Text></View>
       <Text style={s.itemMeta}>{i.quantity} × ₹{money(i.unitPrice)}  ·  Tax {money(i.taxPercent)}%</Text>
       <Text style={s.itemMeta}>Delivered quantity: {money(i.deliveredQty)}</Text>
      </View>):<Text style={s.itemMeta}>No item details available.</Text>}
      <View style={s.divider}/>
      <View style={s.billRow}><Text style={s.billLabel}>Subtotal</Text><Text style={s.billValue}>₹{money(o.subtotal)}</Text></View>
      <View style={s.billRow}><Text style={s.billLabel}>Tax</Text><Text style={s.billValue}>₹{money(o.taxAmount)}</Text></View>
      <View style={s.billRow}><Text style={s.billLabel}>Delivery fee</Text><Text style={s.billValue}>₹{money(o.deliveryFee)}</Text></View>
      <View style={s.billRow}><Text style={s.billLabel}>Discount</Text><Text style={s.discountValue}>−₹{money(o.discount)}</Text></View>
      <View style={s.finalRow}><Text style={s.finalLabel}>Final total</Text><Text style={s.finalValue}>₹{money(o.totalAmount)}</Text></View>
      <Text style={s.paymentNote}>Payment: {(o.paymentMode||'—').replace(/_/g,' ')} · {(o.paymentStatus||'—').replace(/_/g,' ')}</Text>
     </View>:null}
     {address.length?<View style={s.addressBox}><Text style={s.addressLabel}>DELIVERY ADDRESS</Text>{address.map((line,index)=><Text key={index} style={s.addressText}>{line}</Text>)}</View>:null}
     {o.status==='SCHEDULED'?<Pressable accessibilityRole="button" onPress={()=>cancel(o.id)} style={({pressed})=>[s.cancelButton,pressed&&s.pressed]}><Text style={s.cancelText}>Cancel order</Text></Pressable>:null}
    </View>;
   })}
   <Text style={s.footer}>FRESHNESS, AT YOUR DOORSTEP</Text>
  </ScrollView>
 </View>;
}

const s=StyleSheet.create({
 root:{flex:1,backgroundColor:c.bg},scroll:{flex:1},glowTop:{position:'absolute',top:-100,right:-90,width:260,height:260,borderRadius:160,backgroundColor:'#c7e5ce',opacity:.48},glowBottom:{position:'absolute',bottom:90,left:-120,width:250,height:250,borderRadius:160,backgroundColor:'#f5dcae',opacity:.34},
 content:{paddingHorizontal:20,paddingTop:58,paddingBottom:124,gap:15},header:{gap:7,marginBottom:5},eyebrow:{fontSize:10,fontWeight:'900',letterSpacing:2,color:'#568a68'},heading:{fontSize:34,fontWeight:'900',letterSpacing:-.8,color:c.ink},sub:{fontSize:13,color:c.muted,lineHeight:19},countPill:{alignSelf:'flex-start',backgroundColor:c.mint,borderRadius:30,paddingHorizontal:12,paddingVertical:7,marginTop:5},countText:{fontSize:10,fontWeight:'900',letterSpacing:1,color:c.green},
 card:{backgroundColor:c.white,borderRadius:24,padding:17,borderWidth:1,borderColor:'rgba(255,255,255,0.96)',gap:13,shadowColor:'#173b2d',shadowOpacity:.09,shadowRadius:16,shadowOffset:{width:0,height:7},elevation:4},
 cardTop:{flexDirection:'row',justifyContent:'space-between',alignItems:'center',gap:10},orderIdentity:{flex:1,gap:3},orderLabel:{fontSize:9,fontWeight:'900',letterSpacing:1.5,color:c.muted},cardTitle:{fontSize:15,fontWeight:'900',color:c.ink},status:{fontSize:9,fontWeight:'900',letterSpacing:.5,paddingHorizontal:10,paddingVertical:7,borderRadius:20,overflow:'hidden'},done:{backgroundColor:'#dff1e3',color:'#176b46'},cancelled:{backgroundColor:'#fbe8e8',color:'#a33'},failed:{backgroundColor:'#ffebe1',color:'#a34d2b'},pending:{backgroundColor:'#fff3dc',color:'#94610b'},
 metaRow:{flexDirection:'row',gap:12},metaBlock:{flex:1,backgroundColor:'rgba(226,240,228,0.52)',borderRadius:13,padding:11,gap:4},metaLabel:{fontSize:8,fontWeight:'900',letterSpacing:1,color:c.muted},metaValue:{fontSize:12,fontWeight:'800',color:c.ink},
 totalRow:{flexDirection:'row',justifyContent:'space-between',alignItems:'center',borderTopWidth:1,borderTopColor:c.line,paddingTop:12},totalLabel:{fontSize:9,fontWeight:'900',letterSpacing:1,color:c.muted},total:{fontSize:25,fontWeight:'900',color:c.green,marginTop:3},paymentState:{fontSize:10,fontWeight:'900',color:c.green,backgroundColor:c.mint,paddingHorizontal:10,paddingVertical:7,borderRadius:20,overflow:'hidden'},
 expandButton:{backgroundColor:'#174d38',borderRadius:14,paddingHorizontal:15,paddingVertical:13,flexDirection:'row',alignItems:'center',justifyContent:'space-between'},expandText:{fontSize:12,fontWeight:'900',color:'#fffdf7'},expandIcon:{fontSize:17,fontWeight:'900',color:'#f3d79e'},pressed:{opacity:.78,transform:[{scale:.99}]},
 breakdown:{backgroundColor:'rgba(226,240,228,0.62)',borderRadius:17,padding:13,gap:10,borderWidth:1,borderColor:c.line},sectionTitle:{fontSize:10,fontWeight:'900',letterSpacing:1.1,color:c.green},item:{borderBottomWidth:1,borderBottomColor:c.line,paddingBottom:9,gap:4},itemTop:{flexDirection:'row',justifyContent:'space-between',alignItems:'flex-start',gap:8},itemName:{flex:1,fontSize:12,fontWeight:'800',color:c.ink},itemAmount:{fontSize:12,fontWeight:'900',color:c.ink},itemMeta:{fontSize:10,color:c.muted,lineHeight:15},divider:{height:1,backgroundColor:c.line,marginVertical:2},billRow:{flexDirection:'row',justifyContent:'space-between',alignItems:'center'},billLabel:{fontSize:11,color:c.muted,fontWeight:'700'},billValue:{fontSize:12,color:c.ink,fontWeight:'800'},discountValue:{fontSize:12,color:'#176b46',fontWeight:'800'},finalRow:{flexDirection:'row',justifyContent:'space-between',alignItems:'center',borderTopWidth:1,borderTopColor:c.line,paddingTop:10,marginTop:2},finalLabel:{fontSize:12,fontWeight:'900',color:c.green},finalValue:{fontSize:18,fontWeight:'900',color:c.green},paymentNote:{fontSize:10,color:c.muted,marginTop:2},
 addressBox:{borderTopWidth:1,borderTopColor:c.line,paddingTop:11,gap:3},addressLabel:{fontSize:9,fontWeight:'900',letterSpacing:1,color:c.muted,marginBottom:2},addressText:{fontSize:11,color:'#536d60',lineHeight:16},cancelButton:{alignSelf:'flex-start',paddingVertical:7,paddingHorizontal:2},cancelText:{fontSize:12,fontWeight:'900',color:'#a33'},
 stateCard:{backgroundColor:c.white,borderRadius:22,padding:22,alignItems:'center',gap:10,borderWidth:1,borderColor:'rgba(255,255,255,.95)'},stateText:{fontSize:12,color:c.muted},stateTitle:{fontSize:18,fontWeight:'900',color:c.ink},emptyIcon:{fontSize:32},retry:{backgroundColor:c.green,borderRadius:12,paddingHorizontal:18,paddingVertical:11,marginTop:3},retryText:{fontSize:12,fontWeight:'900',color:'#fff'},footer:{textAlign:'center',fontSize:9,fontWeight:'900',letterSpacing:1.5,color:'rgba(23,77,56,.38)',paddingVertical:12}
});