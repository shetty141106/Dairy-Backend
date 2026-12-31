import {Tabs} from 'expo-router';

export default function TabsLayout(){
  return (
    <Tabs
      screenOptions={{
        headerShown:false,
        tabBarActiveTintColor:'#176b46',
        tabBarInactiveTintColor:'#789086',
        tabBarStyle:{
          backgroundColor:'#ffffff',
          borderTopColor:'#e0ebe4',
          height:64,
          paddingTop:7,
          paddingBottom:7,
          paddingHorizontal:2,
          elevation:10,
        },
        tabBarItemStyle:{
          flex:1,
          minWidth:0,
          paddingHorizontal:0,
        },
        tabBarLabelStyle:{
          fontSize:10,
          fontWeight:'600',
          includeFontPadding:false,
        },
      }}
    >
      <Tabs.Screen name="index" options={{title:'Home'}}/>
      <Tabs.Screen name="products" options={{title:'Products'}}/>
      <Tabs.Screen name="orders" options={{title:'Orders'}}/>
      <Tabs.Screen name="subscriptions" options={{title:'Subs'}}/>
      <Tabs.Screen name="addresses" options={{href:null}}/>
      <Tabs.Screen name="profile" options={{title:'Profile'}}/>
    </Tabs>
  );
}
