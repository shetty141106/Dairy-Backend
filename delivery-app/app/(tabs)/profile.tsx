import React from 'react';
import {ActivityIndicator, Alert, Pressable, StyleSheet, Text, View} from 'react-native';
import {router, type Href} from 'expo-router';
import {Live, Card} from '../../components/Screen';
import {auth, errorMessage} from '../../lib/api';

export default function Profile(){
 const [signingOut,setSigningOut]=React.useState(false);
 const signOut=()=>Alert.alert('Sign out?','You will need to verify your registered mobile number to sign in again.',[
  {text:'Cancel',style:'cancel'},
  {text:'Sign out',style:'destructive',onPress:()=>{setSigningOut(true);void auth.logout().catch(e=>Alert.alert('Session ended',errorMessage(e))).finally(()=>{setSigningOut(false);router.replace('/login' as Href);});}}
 ]);
 return <Live title="Your profile" path="/auth/me" render={x=><>
  <Card><Text style={s.kicker}>DELIVERY PARTNER</Text><Text style={s.name}>{x.fullName||'Delivery partner'}</Text><Text style={s.phone}>{x.phone||'Phone unavailable'}</Text><View style={s.divider}/><Text style={s.caption}>Signed in with your registered delivery account.</Text></Card>
  <Card><Text style={s.heading}>Account</Text><Text style={s.caption}>Your phone number is managed by your branch administrator.</Text><Pressable accessibilityRole="button" accessibilityLabel="Sign out" disabled={signingOut} onPress={signOut} style={({pressed})=>[s.signout,(pressed||signingOut)&&s.pressed]}>{signingOut?<ActivityIndicator color="#fda4af"/>:<Text style={s.signoutText}>Sign out</Text>}</Pressable></Card>
 </>}/>;
}
const s=StyleSheet.create({kicker:{color:'#a7f3d0',fontSize:10,fontWeight:'800',letterSpacing:2},name:{color:'#f3f7ff',fontSize:25,fontWeight:'900'},phone:{color:'#9aacc4',fontSize:15},divider:{height:1,backgroundColor:'rgba(255,255,255,0.12)'},caption:{color:'#9aacc4',fontSize:13,lineHeight:20},heading:{color:'#f3f7ff',fontSize:17,fontWeight:'800'},signout:{borderWidth:1,borderColor:'rgba(251,113,133,0.5)',borderRadius:14,padding:14,alignItems:'center'},signoutText:{color:'#fda4af',fontWeight:'800'},pressed:{opacity:.6}});
