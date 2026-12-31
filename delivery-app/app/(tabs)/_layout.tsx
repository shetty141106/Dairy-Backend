import {Tabs} from 'expo-router';
export default function TabsLayout(){return <Tabs screenOptions={{headerShown:false,tabBarActiveTintColor:'#176b46'}}><Tabs.Screen name="index" options={{title:"Home"}}/><Tabs.Screen name="runs" options={{title:"Runs"}}/><Tabs.Screen name="history" options={{title:"History"}}/><Tabs.Screen name="profile" options={{title:"Profile"}}/></Tabs>}
