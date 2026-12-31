import React from 'react';
import {router} from 'expo-router';
import {Page,Card,Line,Button} from '../../components/Screen';

export default function Home(){
 return <Page title="Welcome to DairyOS">
  <Card><Line>Fresh dairy, delivered to your doorstep.</Line><Line>Browse today's catalogue, choose your delivery slot and place an order in a few steps.</Line><Button title="Shop products" onPress={()=>router.push('/(tabs)/products')}/><Button title="View shopping cart" onPress={()=>router.push('/cart')}/></Card>
  <Card><Line>Manage your DairyOS account</Line><Button title="Your orders" onPress={()=>router.push('/(tabs)/orders')}/><Button title="Delivery addresses" onPress={()=>router.push('/(tabs)/addresses')}/><Button title="Profile & billing" onPress={()=>router.push('/(tabs)/profile')}/></Card>
 </Page>;
}
