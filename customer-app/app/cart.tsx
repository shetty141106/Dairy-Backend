import React from 'react';
import {ActivityIndicator,Alert,Pressable,ScrollView,StyleSheet,Text,TextInput,View} from 'react-native';
import {useFocusEffect,router} from 'expo-router';
import {api,errorMessage} from '../lib/api';
import {readCart,changeCartQuantity,clearCart, type CartItem} from '../lib/cart';

type Address={id:number;label:string;line1:string;line2?:string;landmark?:string;city:string;pincode:string;deliveryAreaId:number|null;isDefault:boolean};
type Slot={id:number;name:string;startTime:string;endTime:string;cutoffTime:string;cutoffDaysBefore:number};
const c={bg:'#f4f1e8',ink:'#173b2d',green:'#174d38',muted:'#718278',white:'rgba(255,255,255,0.80)',line:'rgba(23,77,56,0.13)'};
const dateAfter=(days:number)=>{const d=new Date();d.setDate(d.getDate()+days);return [d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-');};
const earliestForSlot=(slot:Slot)=>{const now=new Date();const currentTime=String(now.getHours()).padStart(2,'0')+':'+String(now.getMinutes()).padStart(2,'0');const cutoff=String(slot.cutoffTime||'00:00').slice(0,5);const days=slot.cutoffDaysBefore>0&&currentTime>cutoff?slot.cutoffDaysBefore+1:1;return dateAfter(days);};
export default function Cart(){
 const [items,setItems]=React.useState<CartItem[]>([]);
 const [addresses,setAddresses]=React.useState<Address[]>([]);
 const [slots,setSlots]=React.useState<Slot[]>([]);
 const [addressId,setAddressId]=React.useState<number|null>(null);
 const [slotId,setSlotId]=React.useState<number|null>(null);
 const [paymentMode,setPaymentMode]=React.useState<'ACCOUNT'|'COD'>('ACCOUNT');
 const [deliveryDate,setDeliveryDate]=React.useState(dateAfter(1));
 const [loading,setLoading]=React.useState(true);
 const [busy,setBusy]=React.useState(false);
 const [error,setError]=React.useState('');
 const [idempotencyKey,setIdempotencyKey]=React.useState('');
 const load=React.useCallback(async()=>{
  setLoading(true);setError('');
  try{
   // Load the local cart first; a failed address/slot request must never hide it.
   const savedCart=await readCart();
   setItems(savedCart);
   const [addressResult,optionsResult]=await Promise.allSettled([
    api.get('/customer/addresses'),
    api.get('/customer/delivery-options')
   ]);
   const failures:string[]=[];
   if(addressResult.status==='fulfilled'){
    const raw=addressResult.value.data;
    const addressList:Address[]=Array.isArray(raw)?raw:[];
    setAddresses(addressList);
    setAddressId(current=>current!==null&&addressList.some(a=>Number(a.id)===Number(current))?current:(addressList.find(a=>a.isDefault)?.id??addressList[0]?.id??null));
   }else{
    setAddresses([]);
    failures.push('Addresses: '+errorMessage(addressResult.reason));
   }
   if(optionsResult.status==='fulfilled'){
    const raw=optionsResult.value.data;
    const slotList:Slot[]=Array.isArray(raw?.slots)?raw.slots:[];
    setSlots(slotList);
    setSlotId(current=>current!==null&&slotList.some(s=>Number(s.id)===Number(current))?current:(slotList[0]?.id??null));
    const preferred=slotList[0];
    if(preferred){const min=earliestForSlot(preferred);setDeliveryDate(current=>current<min?min:current);}
   }else{
    setSlots([]);
    failures.push('Delivery slots: '+errorMessage(optionsResult.reason));
   }
   if(failures.length)setError(failures.join('\\n'));
  }catch(e){setError(errorMessage(e));}
  finally{setLoading(false);}
 },[]);
 useFocusEffect(React.useCallback(()=>{void load();},[load]));
 const updateQuantity=async(id:number,delta:number)=>{try{setItems(await changeCartQuantity(id,delta));setIdempotencyKey('');}catch(e){Alert.alert('Cart update failed',errorMessage(e));}};
 const total=items.reduce((sum,item)=>sum+item.price*item.quantity,0);
 const selectedAddress=addresses.find(a=>a.id===addressId);
 const placeOrder=async()=>{
  if(!items.length){Alert.alert('Your cart is empty','Add products before checkout.');return;}
  if(!selectedAddress){Alert.alert('Delivery address required','Add a delivery address first.');return;}
  if(!selectedAddress.deliveryAreaId){Alert.alert('Delivery area required','Edit this address and select the correct delivery area before ordering.');return;}
  if(!slotId){Alert.alert('Delivery slot unavailable','There are no active delivery slots for your branch. Contact the dairy admin.');return;}
  const selectedSlot=slots.find(s=>s.id===slotId);const minimumDate=selectedSlot?earliestForSlot(selectedSlot):dateAfter(1);if(!/^\d{4}-\d{2}-\d{2}$/.test(deliveryDate)||deliveryDate<minimumDate){Alert.alert('Invalid delivery date','This slot requires delivery on or after '+minimumDate+'. Please choose a later date.');return;}
  setBusy(true);
  const key=idempotencyKey||('cust-'+Date.now().toString(36)+'-'+Math.random().toString(36).slice(2,12));
  setIdempotencyKey(key);
  try{
   const response=await api.post('/customer/orders',{addressId:selectedAddress.id,deliveryDate,slotId,paymentMode:paymentMode==='COD'?'COD':null,items:items.map(x=>({variantId:x.variantId,quantity:x.quantity}))},{headers:{'Idempotency-Key':key}});
   await clearCart();setItems([]);setIdempotencyKey('');
   Alert.alert('Order placed',`Order ${response.data?.orderNo||''} has been scheduled.`,[{text:'View orders',onPress:()=>router.replace('/(tabs)/orders')}]);
  }catch(e){Alert.alert('Unable to place order',errorMessage(e)+' Your cart is saved; you can retry safely.');}
  finally{setBusy(false);}
 };
 return <ScrollView style={s.page} contentContainerStyle={s.content} keyboardShouldPersistTaps="handled">
  <Text style={s.eyebrow}>YOUR BASKET</Text><Text style={s.heading}>Shopping cart</Text><Text style={s.sub}>Review your dairy essentials before checkout.</Text>
  {loading?<ActivityIndicator size="large" color={c.green}/>:null}
  {error?<View style={s.card}><Text style={s.error}>{error}</Text><Text onPress={()=>void load()} style={s.link}>Try again</Text></View>:null}
  {!loading&&!error&&items.length===0?<View style={s.card}><Text style={s.cardTitle}>Your cart is empty</Text><Text style={s.sub}>Explore fresh products and add your favourites.</Text><Action label="Browse products" onPress={()=>router.push('/(tabs)/products')}/></View>:null}
  {items.map(item=><View key={item.variantId} style={s.card}><Text style={s.cardTitle}>{item.productName}</Text><Text style={s.sub}>{item.packSize} {item.unit} • ₹{item.price.toFixed(2)} each</Text><View style={s.row}><View style={s.qty}><Text onPress={()=>void updateQuantity(item.variantId,-1)} style={s.qtyButton}>−</Text><Text style={s.qtyValue}>{item.quantity}</Text><Text onPress={()=>void updateQuantity(item.variantId,1)} style={s.qtyButton}>＋</Text></View><Text style={s.price}>₹{(item.price*item.quantity).toFixed(2)}</Text></View></View>)}
  {items.length>0?<>
   <View style={s.card}><Text style={s.cardTitle}>Delivery details</Text>
    <Text style={s.label}>Deliver to</Text>
    {addresses.map(a=><Pressable key={a.id} accessibilityRole="radio" accessibilityState={{selected:Number(addressId)===Number(a.id)}} onPress={()=>{setAddressId(Number(a.id));setIdempotencyKey('');}} style={[s.option,Number(addressId)===Number(a.id)&&s.selected]}><View style={s.optionRow}><Text style={s.optionTitle}>{a.label}{a.isDefault?' • Default':''}</Text><Text style={s.radio}>{Number(addressId)===Number(a.id)?'●':'○'}</Text></View><Text style={s.sub}>{a.line1}, {a.city} - {a.pincode}</Text>{!a.deliveryAreaId?<Text style={s.warning}>Delivery area not selected — edit this address</Text>:null}</Pressable>)}
    {!addresses.length?<Text style={s.sub}>No saved address. Add one to continue.</Text>:null}
    <Action label={addresses.length?'Manage addresses':'Add delivery address'} onPress={()=>router.push('/(tabs)/addresses')}/>
    <Text style={s.label}>Delivery date (YYYY-MM-DD)</Text><TextInput value={deliveryDate} onChangeText={value=>{setDeliveryDate(value);setIdempotencyKey('');}} placeholder="YYYY-MM-DD" style={s.input}/>
    <Text style={s.label}>Delivery slot</Text>
    {slots.map(slot=><Pressable key={slot.id} accessibilityRole="radio" accessibilityState={{selected:Number(slotId)===Number(slot.id)}} onPress={()=>{setSlotId(Number(slot.id));setIdempotencyKey('');const min=earliestForSlot(slot);setDeliveryDate(current=>current<min?min:current);}} style={[s.option,Number(slotId)===Number(slot.id)&&s.selected]}><View style={s.optionRow}><Text style={s.optionTitle}>{slot.name}</Text><Text style={s.radio}>{Number(slotId)===Number(slot.id)?'●':'○'}</Text></View><Text style={s.sub}>{String(slot.startTime).slice(0,5)} – {String(slot.endTime).slice(0,5)}</Text></Pressable>)}
    {!slots.length?<Text style={s.warning}>No active delivery slots configured for your branch.</Text>:null}
   </View>
   <View style={s.card}><Text style={s.cardTitle}>Payment method</Text>
    <Pressable accessibilityRole="radio" accessibilityState={{selected:paymentMode==='ACCOUNT'}} onPress={()=>{setPaymentMode('ACCOUNT');setIdempotencyKey('');}} style={[s.option,paymentMode==='ACCOUNT'&&s.selected]}><View style={s.optionRow}><Text style={s.optionTitle}>Use account billing</Text><Text style={s.radio}>{paymentMode==='ACCOUNT'?'●':'○'}</Text></View><Text style={s.sub}>Use the billing mode configured for your customer account.</Text></Pressable>
    <Pressable accessibilityRole="radio" accessibilityState={{selected:paymentMode==='COD'}} onPress={()=>{setPaymentMode('COD');setIdempotencyKey('');}} style={[s.option,paymentMode==='COD'&&s.selected]}><View style={s.optionRow}><Text style={s.optionTitle}>Cash on Delivery (COD)</Text><Text style={s.radio}>{paymentMode==='COD'?'●':'○'}</Text></View><Text style={s.sub}>Pay the delivery partner in cash when your order arrives.</Text></Pressable>
   </View>
   <View style={s.totalCard}><Text style={s.sub}>Estimated item total (taxes/fees are confirmed by the server)</Text><Text style={s.total}>₹{total.toFixed(2)}</Text><Text style={s.sub}>{paymentMode==='COD'?'Payment due in cash at delivery.':'Payment mode follows your account billing setting. No online payment is collected in this checkout.'}</Text><Pressable disabled={busy||loading} onPress={()=>void placeOrder()} style={[s.checkout,(busy||loading)&&{opacity:.6}]}>{busy?<ActivityIndicator color="#fff"/>:<Text style={s.checkoutText}>Place order</Text>}</Pressable></View>
  </>:null}
 </ScrollView>;
}
function Action({label,onPress}:{label:string;onPress:()=>void}){return <Pressable onPress={onPress} style={s.action}><Text style={s.actionText}>{label}</Text></Pressable>;}
const s=StyleSheet.create({page:{flex:1,backgroundColor:c.bg},content:{padding:22,paddingTop:58,paddingBottom:50,gap:14},eyebrow:{fontSize:11,fontWeight:'800',letterSpacing:2,color:c.green},heading:{fontSize:32,fontWeight:'800',color:c.ink},sub:{fontSize:13,color:c.muted,lineHeight:19},card:{backgroundColor:c.white,borderRadius:20,padding:18,borderWidth:1,borderColor:c.line,gap:12,elevation:2},cardTitle:{fontSize:18,fontWeight:'800',color:c.ink},row:{flexDirection:'row',alignItems:'center',justifyContent:'space-between'},qty:{flexDirection:'row',alignItems:'center',gap:18},qtyButton:{fontSize:22,fontWeight:'800',color:c.green,paddingHorizontal:8},qtyValue:{fontSize:16,fontWeight:'800',color:c.ink},price:{fontSize:17,fontWeight:'800',color:c.ink},label:{fontSize:13,fontWeight:'800',color:c.ink,marginTop:6},option:{borderWidth:1,borderColor:c.line,borderRadius:13,padding:12,gap:5},selected:{borderColor:c.green,backgroundColor:'rgba(184,224,192,0.28)'},optionTitle:{fontSize:14,fontWeight:'800',color:c.ink},optionRow:{flexDirection:'row',alignItems:'center',justifyContent:'space-between'},radio:{fontSize:18,fontWeight:'900',color:c.green},warning:{fontSize:12,color:'#f0bd73',fontWeight:'700'},action:{borderWidth:1,borderColor:c.green,borderRadius:12,padding:12,alignItems:'center'},actionText:{color:c.green,fontWeight:'800'},input:{borderWidth:1,borderColor:c.line,borderRadius:12,padding:13,color:c.ink,backgroundColor:'rgba(255,255,255,0.08)'},totalCard:{backgroundColor:'#174d38',borderRadius:20,padding:20,gap:10},total:{fontSize:30,fontWeight:'900',color:'#fffdf7'},checkout:{backgroundColor:c.green,padding:16,borderRadius:13,alignItems:'center',marginTop:5},checkoutText:{color:'#fff',fontSize:16,fontWeight:'900'},error:{color:'#a33',fontWeight:'700'},link:{color:c.green,fontWeight:'800'}});
