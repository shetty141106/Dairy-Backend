import React from 'react';
import {Alert} from 'react-native';
import {Live,Card,Line,Button,Field} from '../components/Screen';
import {api,errorMessage} from '../lib/api';
import {useLocalSearchParams} from 'expo-router';

type Stop={id:number;sequenceNo:number;orderNo:string;status:string;addressSnapshot:string;orderTotal:number;proofType?:'OTP'|'PHOTO'|'SIGNATURE'};

export default function Run(){
  const {id}=useLocalSearchParams<{id:string}>();
  const [otps,setOtps]=React.useState<Record<number,string>>({});
  const [busyStop,setBusyStop]=React.useState<number|null>(null);

  const start=async(stopId:number)=>{
    setBusyStop(stopId);
    try{
      await api.post('/delivery/stops/'+stopId+'/start');
      Alert.alert('Stop started','Ask the customer for the delivery OTP when handing over the order.');
    }catch(e){Alert.alert('Unable to start stop',errorMessage(e));}
    finally{setBusyStop(null);}
  };

  const complete=async(stop:Stop)=>{
    const otp=(otps[stop.id]||'').trim();
    if(stop.proofType==='OTP'&&!/^\d{4}$/.test(otp)){
      Alert.alert('Delivery OTP required','Enter the 4-digit OTP shared by the customer.');
      return;
    }
    setBusyStop(stop.id);
    try{
      await api.post('/delivery/stops/'+stop.id+'/complete',{otp:otp||null});
      setOtps(current=>({...current,[stop.id]:''}));
      Alert.alert('Delivery completed','The order has been marked as delivered.');
    }catch(e){Alert.alert('Unable to complete delivery',errorMessage(e));}
    finally{setBusyStop(null);}
  };

  return <Live title="Run details" path={'/delivery/runs/'+id} render={(run:any)=>{
    const stops:Stop[]=Array.isArray(run?.stops)?run.stops:[];
    return <>
      <Card><Line>{run?.runNo} • {run?.status}</Line><Line>{stops.length} delivery stops</Line></Card>
      {stops.map(stop=><Card key={stop.id}>
        <Line>#{stop.sequenceNo} • {stop.orderNo} • {stop.status}</Line>
        <Line>{stop.addressSnapshot}</Line>
        <Line>₹{Number(stop.orderTotal||0).toFixed(2)}</Line>
        {stop.status==='SCHEDULED'||stop.status==='ASSIGNED'?
          <Button title={busyStop===stop.id?'Please wait…':'Start stop'} onPress={()=>void start(stop.id)}/>:null}
        {stop.status==='OUT_FOR_DELIVERY'&&stop.proofType==='OTP'?
          <Field value={otps[stop.id]||''} onChangeText={value=>setOtps(current=>({...current,[stop.id]:value.replace(/\D/g,'').slice(0,4)}))} placeholder="Enter customer 4-digit OTP"/>:null}
        {stop.status==='OUT_FOR_DELIVERY'?
          <Button title={busyStop===stop.id?'Please wait…':'Confirm delivery'} onPress={()=>void complete(stop)}/>:null}
      </Card>)}
      {stops.length===0?<Card><Line>No stops assigned to this run yet.</Line></Card>:null}
    </>;
  }}/>;
}
