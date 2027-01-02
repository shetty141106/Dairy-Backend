import React from 'react';
import {ActivityIndicator,RefreshControl,ScrollView,StyleSheet,Text,View,Pressable} from 'react-native';
import {useFocusEffect,router} from 'expo-router';
import {api,errorMessage} from '../../lib/api';
const green='#a7f3d0',ink='#f3f7ff',muted='#9aacc4';
export default function History(){
 const [runs,setRuns]=React.useState<any[]>([]),[loading,setLoading]=React.useState(true),[error,setError]=React.useState(''),[refreshing,setRefreshing]=React.useState(false);
 const load=React.useCallback(async()=>{setError('');try{const r=await api.get('/delivery/runs/history');setRuns(Array.isArray(r.data)?r.data:[]);}catch(e){setError(errorMessage(e));}finally{setLoading(false);setRefreshing(false);}},[]);
 useFocusEffect(React.useCallback(()=>{void load();},[load]));
 const stops=runs.flatMap(run=>(run.stops||[]).filter((stop:any)=>['DELIVERED','FAILED','CANCELLED'].includes(stop.status)).map((stop:any)=>({...stop,runNo:run.runNo,deliveryDate:run.deliveryDate,runId:run.id})));
 const delivered=stops.filter(x=>x.status==='DELIVERED'),failed=stops.filter(x=>x.status==='FAILED');
 return <ScrollView style={s.page} contentContainerStyle={s.content} refreshControl={<RefreshControl refreshing={refreshing} onRefresh={()=>{setRefreshing(true);void load();}} tintColor={green}/>}>
 <Text style={s.kicker}>YOUR COMPLETED WORK</Text><Text style={s.title}>Delivery history</Text><Text style={s.muted}>Delivered, failed and cancelled orders from your assigned runs.</Text>
 {loading?<ActivityIndicator color={green}/>:null}{error?<Text style={s.error}>{error}</Text>:null}
 {!loading&&!error?<View style={s.metrics}><View style={s.metric}><Text style={s.metricValue}>{delivered.length}</Text><Text style={s.muted}>Delivered</Text></View><View style={s.metric}><Text style={s.metricValue}>{failed.length}</Text><Text style={s.muted}>Failed</Text></View><View style={s.metric}><Text style={s.metricValue}>{runs.length}</Text><Text style={s.muted}>Past runs</Text></View></View>:null}
 {!loading&&!error&&!stops.length?<View style={s.card}><Text style={s.heading}>No delivery records yet</Text><Text style={s.muted}>Delivered and failed orders will appear here after you complete a run.</Text></View>:null}
 {stops.map(stop=><Pressable key={stop.id} onPress={()=>router.push({pathname:'/run',params:{id:String(stop.runId)}})} style={s.card}>
 <View style={s.row}><Text style={s.heading}>{stop.orderNo}</Text><Text style={[s.pill,stop.status==='FAILED'&&s.failed]}>{stop.status}</Text></View>
 <Text style={s.muted}>{stop.runNo} • {stop.deliveryDate}</Text><Text style={s.amount}>₹{Number(stop.orderTotal||0).toFixed(2)} • {stop.paymentMode||'Payment unavailable'}</Text>
 {stop.deliveredAt?<Text style={s.muted}>Delivered: {new Date(stop.deliveredAt).toLocaleString()}</Text>:null}
 {stop.failureNote?<Text style={s.failureNote}>Reason: {stop.failureNote}</Text>:null}
 <Text style={s.link}>View order items and run details →</Text></Pressable>)}
 </ScrollView>;
}
const s=StyleSheet.create({page:{flex:1,backgroundColor:'#07111f'},content:{padding:22,paddingTop:58,paddingBottom:110,gap:14},kicker:{fontSize:11,fontWeight:'800',letterSpacing:2,color:green},title:{fontSize:30,fontWeight:'800',color:ink},muted:{fontSize:12,color:muted,lineHeight:19},card:{backgroundColor:'rgba(255,255,255,0.09)',borderRadius:18,padding:17,gap:9,borderWidth:1,borderColor:'rgba(255,255,255,0.16)'},row:{flexDirection:'row',justifyContent:'space-between',alignItems:'center',gap:8},heading:{fontSize:17,fontWeight:'800',color:ink},pill:{fontSize:10,fontWeight:'800',color:green,backgroundColor:'rgba(167,243,208,0.14)',padding:7,borderRadius:8,overflow:'hidden'},failed:{color:'#ffb4a9',backgroundColor:'rgba(255,100,100,0.15)'},amount:{fontSize:15,fontWeight:'900',color:green},link:{fontSize:12,color:green,fontWeight:'800',paddingTop:4},error:{color:'#ff9d9d',fontWeight:'700'},metrics:{flexDirection:'row',gap:9},metric:{flex:1,backgroundColor:'rgba(255,255,255,0.08)',borderRadius:14,padding:13,gap:5},metricValue:{fontSize:23,fontWeight:'900',color:green},failureNote:{fontSize:12,color:'#ffb4a9'},});
