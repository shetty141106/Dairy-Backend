import React from 'react';
import {ActivityIndicator, RefreshControl, ScrollView, StyleSheet, Text, View} from 'react-native';
import {useFocusEffect} from 'expo-router';
import {api,errorMessage} from '../../lib/api';
import {addCartItem} from '../../lib/cart';
import {router} from 'expo-router';
import {Alert} from 'react-native';

type Variant={id:number;sku:string;packSize:string;unit:string;mrp:string|number; sellingPrice:string|number;isAvailable:boolean};
type Product={id:number;name:string;description?:string;categoryName?:string;productType?:string;isSubscribable:boolean;variants:Variant[];imageUrls?:string[]};

const palette={bg:'#071d18',ink:'#f1fff7',green:'#a7edc6',muted:'#b7cfc1',white:'rgba(255,255,255,0.10)',line:'rgba(255,255,255,0.16)'};
export default function Products(){
 const add=async(product:Product,v:Variant)=>{try{await addCartItem({variantId:v.id,productId:product.id,productName:product.name,packSize:v.packSize,unit:v.unit,price:Number(v.sellingPrice)});Alert.alert('Added to cart',product.name+' • '+v.packSize+' added.');}catch(e){Alert.alert('Unable to add item',errorMessage(e));}};
 const [items,setItems]=React.useState<Product[]>([]);const [loading,setLoading]=React.useState(true);const [refreshing,setRefreshing]=React.useState(false);const [error,setError]=React.useState('');
 const load=React.useCallback(async()=>{setError('');try{const response=await api.get('/customer/catalog/products');const body=response.data; if(!Array.isArray(body)) throw new Error('Unexpected catalogue response. Expected a product list.');setItems(body);}catch(e){setError(errorMessage(e));}finally{setLoading(false);setRefreshing(false);}},[]);
 useFocusEffect(React.useCallback(()=>{void load();},[load]));
 const refresh=()=>{setRefreshing(true);void load();};
 return <ScrollView style={s.page} contentContainerStyle={s.content} refreshControl={<RefreshControl refreshing={refreshing} onRefresh={refresh}/>}>
  <Text style={s.eyebrow}>FRESH FROM OUR DAIRY</Text><Text style={s.heading}>Our products</Text><Text style={s.sub}>Quality essentials, delivered to your doorstep.</Text><Text onPress={()=>router.push('/cart')} style={s.cartLink}>View cart →</Text>
  {loading?<ActivityIndicator size="large" color={palette.green}/>:null}
  {error?<View style={s.panel}><Text style={s.error}>Couldn't load products</Text><Text style={s.body}>{error}</Text><Text onPress={()=>{setLoading(true);void load();}} style={s.retry}>Try again</Text></View>:null}
  {!loading&&!error&&items.length===0?<View style={s.panel}><Text style={s.cardTitle}>No products available yet</Text><Text style={s.body}>There are currently no active products in the catalogue. Please check again later.</Text></View>:null}
  {items.map(product=><View key={product.id} style={s.card}>
   <View style={s.cardTop}><View style={s.tag}><Text style={s.tagText}>{product.categoryName||product.productType||'DAIRY'}</Text></View>{product.isSubscribable?<Text style={s.subscribable}>SUBSCRIPTION AVAILABLE</Text>:null}</View>
   <Text style={s.cardTitle}>{product.name}</Text>{product.description?<Text style={s.body}>{product.description}</Text>:null}
   {product.variants?.length?product.variants.map(v=><View key={v.id} style={s.variant}><View style={{flex:1}}><Text style={s.variantName}>{v.packSize} {v.unit}</Text><Text style={s.body}>{v.sku}</Text></View><View style={{alignItems:'flex-end'}}><Text style={s.price}>₹{Number(v.sellingPrice).toFixed(2)}</Text>{Number(v.mrp)>Number(v.sellingPrice)?<Text style={s.mrp}>₹{Number(v.mrp).toFixed(2)}</Text>:null}<Text style={v.isAvailable?s.available:s.unavailable}>{v.isAvailable?'Available':'Currently unavailable'}</Text>{v.isAvailable?<Text onPress={()=>void add(product,v)} style={s.add}>＋ Add</Text>:null}</View></View>):<Text style={s.body}>No pack sizes configured.</Text>}
  </View>)}
 </ScrollView>;
}
const s=StyleSheet.create({page:{flex:1,backgroundColor:palette.bg},content:{padding:22,paddingTop:58,paddingBottom:40,gap:14},eyebrow:{fontSize:11,fontWeight:'800',letterSpacing:2,color:palette.green},heading:{fontSize:32,fontWeight:'800',color:palette.ink},sub:{fontSize:15,color:palette.muted,marginBottom:8},card:{backgroundColor:palette.white,borderRadius:22,padding:18,borderWidth:1,borderColor:palette.line,gap:10,elevation:2},cardTop:{flexDirection:'row',justifyContent:'space-between',alignItems:'center',flexWrap:'wrap',gap:8},tag:{backgroundColor:'#e8f3ec',paddingHorizontal:10,paddingVertical:5,borderRadius:20},tagText:{fontSize:10,fontWeight:'800',color:palette.green},subscribable:{fontSize:9,fontWeight:'800',color:palette.green},cardTitle:{fontSize:20,fontWeight:'800',color:palette.ink},body:{fontSize:13,color:palette.muted,lineHeight:19},variant:{borderTopWidth:1,borderTopColor:palette.line,paddingTop:12,marginTop:3,flexDirection:'row',alignItems:'center',gap:10},variantName:{fontWeight:'700',fontSize:14,color:palette.ink},price:{fontWeight:'800',fontSize:18,color:palette.ink},mrp:{fontSize:11,color:palette.muted,textDecorationLine:'line-through'},available:{fontSize:10,color:palette.green,fontWeight:'700'},cartLink:{alignSelf:'flex-end',color:palette.green,fontWeight:'800',paddingVertical:8},add:{marginTop:8,backgroundColor:'#176b46',color:'#fff',overflow:'hidden',paddingHorizontal:13,paddingVertical:8,borderRadius:10,fontWeight:'800'},unavailable:{fontSize:10,color:'#a33',fontWeight:'700'},panel:{backgroundColor:palette.white,padding:20,borderRadius:20,gap:9,borderWidth:1,borderColor:palette.line},error:{color:'#a33',fontSize:16,fontWeight:'800'},retry:{color:palette.green,fontWeight:'800',paddingTop:6}});
