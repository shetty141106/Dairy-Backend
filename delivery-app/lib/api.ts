import axios from 'axios';
import * as SecureStore from 'expo-secure-store';
export const api = axios.create({baseURL:process.env.EXPO_PUBLIC_API_BASE_URL,timeout:15000});
api.interceptors.request.use(async config=>{if(!config.baseURL) throw new Error('Set EXPO_PUBLIC_API_BASE_URL');const token=await SecureStore.getItemAsync('accessToken');if(token) config.headers.Authorization=`Bearer ${token}`;return config;});
export async function clearSession(){await Promise.all([SecureStore.deleteItemAsync('accessToken'),SecureStore.deleteItemAsync('refreshToken')]);}
