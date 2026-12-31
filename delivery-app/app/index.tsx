import React from 'react';
import {ActivityIndicator,StyleSheet,View} from 'react-native';
import {router} from 'expo-router';
import * as SecureStore from 'expo-secure-store';

export default function EntryRoute(){
  React.useEffect(()=>{
    let mounted=true;
    void SecureStore.getItemAsync('accessToken').then(token=>{
      if(!mounted)return;
      router.replace(token?'/(tabs)':'/login');
    }).catch(()=>{
      if(mounted)router.replace('/login');
    });
    return()=>{mounted=false;};
  },[]);
  return <View style={styles.container}><ActivityIndicator size="large" color="#176b46"/></View>;
}

const styles=StyleSheet.create({container:{flex:1,alignItems:'center',justifyContent:'center',backgroundColor:'#f3f7f4'}});
