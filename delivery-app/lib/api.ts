import axios from 'axios';
import * as SecureStore from 'expo-secure-store';
const BASE=process.env.EXPO_PUBLIC_API_BASE_URL;
export const api=axios.create({baseURL:BASE,timeout:15000});
let refresh:Promise<string>|undefined;
async function save(a:any){await SecureStore.setItemAsync('accessToken',a.accessToken);await SecureStore.setItemAsync('refreshToken',a.refreshToken);return a;}
export async function clearSession(){await Promise.all(['accessToken','refreshToken'].map(k=>SecureStore.deleteItemAsync(k)));}
api.interceptors.request.use(async c=>{if(!BASE)throw new Error('Set EXPO_PUBLIC_API_BASE_URL in .env');const t=await SecureStore.getItemAsync('accessToken');if(t)c.headers.Authorization='Bearer '+t;return c;});
api.interceptors.response.use(r=>r,async e=>{const c=e.config;if(e.response?.status!==401||!c||c._retry||c.url?.includes('/auth/'))throw e;c._retry=true;try{const t=await SecureStore.getItemAsync('refreshToken');if(!t)throw e;if(!refresh)refresh=axios.post(BASE+'/auth/refresh',{refreshToken:t,clientType:'MOBILE'}).then(r=>save(r.data)).then(a=>a.accessToken).finally(()=>{refresh=undefined;});const token=await refresh;c.headers.Authorization='Bearer '+token;return api(c);}catch(x){await clearSession();throw x;}});
export const auth={
 login:async(identifier:string,password:string,role:string)=>{const r=await api.post('/auth/login',{identifier,password,clientType:'MOBILE'});if(!r.data.user.roles.includes(role))throw new Error('This account cannot use this app');return save(r.data);},
 requestOtp:(phone:string)=>api.post('/auth/customer/otp/request',{phone}),
 verifyOtp:async(phone:string,otp:string,fullName:string)=>save((await api.post('/auth/customer/otp/verify',{phone,otp,fullName})).data),
 requestDeliveryOtp:(phone:string)=>api.post('/auth/delivery/otp/request',{phone}),
 verifyDeliveryOtp:async(phone:string,otp:string)=>save((await api.post('/auth/delivery/otp/verify',{phone,otp,deviceInfo:'Dairy Delivery App'})).data),
 requestActivationOtp:(phone:string)=>api.post('/auth/activation/request-otp',{phone}),
 verifyActivationOtp:async(phone:string,otp:string)=> (await api.post('/auth/activation/verify-otp',{phone,otp})).data as {activationToken:string;expiresInSeconds:number},
 setActivationPassword:(activationToken:string,password:string)=>api.post('/auth/activation/set-password',{activationToken,password}),
 logout:async()=>{const t=await SecureStore.getItemAsync('refreshToken');try{if(t)await api.post('/auth/logout',{refreshToken:t});}finally{await clearSession();}},
 me:()=>api.get('/auth/me')
};
export function errorMessage(e:any){return e?.response?.data?.message||e?.message||'Something went wrong';}
