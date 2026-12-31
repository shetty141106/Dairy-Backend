import React from 'react';
import {ActivityIndicator,Alert,Pressable,RefreshControl,ScrollView,StyleSheet,Text,TextInput,View} from 'react-native';
import {useFocusEffect,router, type Href} from 'expo-router';
import {api,auth,errorMessage} from '../lib/api';
const c={bg:'#f3f7f4',ink:'#143a2c',green:'#176b46',muted:'#60756a',white:'#fff',gold:'#d6b46a'};
export function Button({title,onPress}:{title:string;onPress:()=>void}){return <Pressable accessibilityRole="button" onPress={onPress} style={s.button}><Text style={s.buttonText}>{title}</Text></Pressable>;}
export function Field({value,onChangeText,placeholder,secureTextEntry=false}:{value:string;onChangeText:(v:string)=>void;placeholder:string;secureTextEntry?:boolean}){return <TextInput style={s.input} value={value} onChangeText={onChangeText} placeholder={placeholder} secureTextEntry={secureTextEntry} autoCapitalize="none"/>;}
export function Page({title,children}:{title:string;children:React.ReactNode}){return <ScrollView style={s.bg} contentContainerStyle={s.page} keyboardShouldPersistTaps="handled"><Text style={s.eyebrow}>DAIRY • FRESH EVERY DAY</Text><Text style={s.title}>{title}</Text>{children}</ScrollView>;}
export function Card({children}:{children:React.ReactNode}){return <View style={s.card}>{children}</View>;}
export function Line({children}:{children:React.ReactNode}){return <Text style={s.line}>{children}</Text>;}
export function Live({title,path,render}:{title:string;path:string;render?:(x:any)=>React.ReactNode}){const [data,setData]=React.useState<any>();const [loading,setLoading]=React.useState(false);const [error,setError]=React.useState('');const load=React.useCallback(async()=>{setLoading(true);setError('');try{setData((await api.get(path)).data);}catch(e){setError(errorMessage(e));}finally{setLoading(false);}},[path]);useFocusEffect(React.useCallback(()=>{void load();},[load]));return <Page title={title}>{loading&&data===undefined?<ActivityIndicator/>:null}{error?<Card><Line>{error}</Line><Button title="Try again" onPress={()=>void load()}/></Card>:null}{data!==undefined?(render?render(data):<Card><Line>{typeof data==='object'?JSON.stringify(data,null,2):String(data)}</Line></Card>):null}{!error&&Array.isArray(data)&&data.length===0?<Card><Line>No records yet.</Line></Card>:null}<Button title="Refresh" onPress={()=>void load()}/></Page>;}
export function Login({role}:{role:string}){
 const isOtpLogin=role==='CUSTOMER'||role==='DELIVERY_PARTNER';
 const isDelivery=role==='DELIVERY_PARTNER';
 const [id,setId]=React.useState('');
 const [pw,setPw]=React.useState('');
 const [otp,setOtp]=React.useState('');
 const [name,setName]=React.useState('');
 const [sent,setSent]=React.useState(false);
 const [activationMode,setActivationMode]=React.useState(false);
 const [activationSent,setActivationSent]=React.useState(false);
 const [activationToken,setActivationToken]=React.useState('');
 const [newPassword,setNewPassword]=React.useState('');
 const [activationComplete,setActivationComplete]=React.useState(false);
 const [err,setErr]=React.useState('');
 const [busy,setBusy]=React.useState(false);
 const run=async(fn:()=>Promise<any>)=>{
  setBusy(true);setErr('');
  try{await fn();}catch(e){setErr(errorMessage(e));}
  finally{setBusy(false);}
 };
 const validPhone=()=>{if(!/^[6-9]\d{9}$/.test(id))throw new Error('Enter a valid 10-digit registered mobile number');};
 const requestOtp=async()=>{
  validPhone();
  if(isDelivery)await auth.requestDeliveryOtp(id);
  else await auth.requestOtp(id);
  setSent(true);
 };
 const verifyOtp=async()=>{
  validPhone();
  if(!/^\d{6}$/.test(otp))throw new Error('Enter a 6-digit OTP');
  if(isDelivery)await auth.verifyDeliveryOtp(id,otp);
  else await auth.verifyOtp(id,otp,name);
  await auth.me();
  router.replace('/(tabs)');
 };
 const requestActivationOtp=async()=>{
  validPhone();
  await auth.requestActivationOtp(id);
  setActivationSent(true);
 };
 const verifyActivationOtp=async()=>{
  validPhone();
  if(!/^\d{6}$/.test(otp))throw new Error('Enter the 6-digit activation OTP');
  const result=await auth.verifyActivationOtp(id,otp);
  setActivationToken(result.activationToken);
 };
 const completeActivation=async()=>{
  if(newPassword.length<8)throw new Error('Password must contain at least 8 characters');
  await auth.setActivationPassword(activationToken,newPassword);
  setActivationComplete(true);
  setActivationMode(false);
  setActivationSent(false);
  setActivationToken('');
  setOtp('');
  setNewPassword('');
  setSent(false);
 };
 const switchActivation=()=>{
  setActivationMode(v=>!v);setActivationSent(false);setActivationToken('');
  setOtp('');setErr('');setActivationComplete(false);
 };
 return (
  <Page title={activationMode?'Activate account':'Welcome back'}>
   <Card>
    <Line>{activationMode?'Activate your delivery partner account using the registered mobile number':isDelivery?'Delivery partner sign in with your registered mobile number':'Sign in to continue'}</Line>
    {activationComplete?<Line>Your account is active. You can now sign in using your registered mobile number and login OTP.</Line>:null}
    <Field value={id} onChangeText={setId} placeholder="10-digit registered mobile number"/>
    {activationMode?(
     <>
      {!activationToken?<>{activationSent?<Field value={otp} onChangeText={setOtp} placeholder="6-digit activation OTP"/>:null}
       <Button title={activationSent?'Verify activation OTP':'Send activation OTP'} onPress={()=>void run(activationSent?verifyActivationOtp:requestActivationOtp)}/>
      </>:<>
       <Line>OTP verified. Create a password to activate your account.</Line>
       <Field value={newPassword} onChangeText={setNewPassword} placeholder="Create password (min. 8 characters)" secureTextEntry/>
       <Button title="Activate account" onPress={()=>void run(completeActivation)}/>
      </>}
      <Button title="Back to sign in" onPress={switchActivation}/>
     </>
    ):isOtpLogin?(
     <>
      {role==='CUSTOMER'&&!sent?<Field value={name} onChangeText={setName} placeholder="Full name (new customers)"/>:null}
      {sent?<Field value={otp} onChangeText={setOtp} placeholder="6-digit OTP"/>:null}
      <Button title={sent?'Verify OTP':'Send OTP'} onPress={()=>void run(sent?verifyOtp:requestOtp)}/>
      {isDelivery?<Button title="Activate account (first-time setup)" onPress={switchActivation}/>:null}
     </>
    ):(
     <>
      <Field value={pw} onChangeText={setPw} placeholder="Password" secureTextEntry/>
      <Button title="Sign in" onPress={()=>void run(async()=>{await auth.login(id,pw,role);router.replace('/(tabs)');})}/>
     </>
    )}
    {busy?<ActivityIndicator/>:null}
    {err?<Line>{err}</Line>:null}
   </Card>
  </Page>
 );
}
const s=StyleSheet.create({bg:{flex:1,backgroundColor:c.bg},page:{padding:22,paddingTop:60,paddingBottom:40,gap:14},eyebrow:{color:c.green,fontWeight:'700',letterSpacing:2,fontSize:11},title:{fontSize:32,fontWeight:'800',color:c.ink,marginBottom:8},card:{backgroundColor:c.white,borderRadius:22,padding:20,gap:12,borderWidth:1,borderColor:'#e0ebe4',shadowColor:c.ink,shadowOpacity:.09,shadowRadius:12,shadowOffset:{width:0,height:6},elevation:3},line:{color:c.ink,fontSize:15,lineHeight:23},button:{backgroundColor:c.green,padding:15,borderRadius:14,alignItems:'center'},buttonText:{color:'white',fontWeight:'700'},input:{borderWidth:1,borderColor:'#d8e4dc',padding:13,borderRadius:12,color:c.ink}});
