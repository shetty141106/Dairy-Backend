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
          paddingHorizontal:4,
          elevation:10,
        },
        tabBarItemStyle:{
          flex:1,
          minWidth:0,
          paddingHorizontal:2,
        },
        tabBarLabelStyle:{
          fontSize:11,
          fontWeight:'600',
          includeFontPadding:false,
        },
      }}
    >
      <Tabs.Screen name="index" options={{title:'Home'}}/>
      <Tabs.Screen name="runs" options={{title:'Runs'}}/>
      <Tabs.Screen name="history" options={{title:'History'}}/>
      <Tabs.Screen name="profile" options={{title:'Profile'}}/>
    </Tabs>
  );
}
