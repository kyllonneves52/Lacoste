import { Stack } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
export default function RootLayout() {
  return <><StatusBar style="light" /><Stack screenOptions={{headerStyle:{backgroundColor:'#101820'},headerTintColor:'#fff',contentStyle:{backgroundColor:'#080d12'}}} /></>;
}
