import {Stack} from 'expo-router';
import {QueryClient,QueryClientProvider} from '@tanstack/react-query';
import {StatusBar} from 'expo-status-bar';
const client=new QueryClient();
export default function Root(){return <QueryClientProvider client={client}><StatusBar style="dark"/><Stack screenOptions={{headerShown:false}}/></QueryClientProvider>;}
