import React,{useState} from 'react';
import {Alert,Text,View,StyleSheet,TouchableOpacity} from 'react-native';
import Screen from '../src/Screen';import {api} from '../src/api';import {requireNativeModule} from 'expo-modules-core';
import { humanValue } from '../src/format';
const Native=requireNativeModule('MozUssd');
export default function Page(){const [agent,setAgent]=useState<any>(null);async function refresh(){try{setAgent({config:await Native.getRemoteConfig(),status:await Native.getRemoteStatus()});}catch(e:any){Alert.alert('Agente USSD',e.message||String(e));}}return <View style={s.page}><Screen title={'Pedidos do dispositivo'} description={'Consulta os pedidos atribuídos a este Android. A execução é feita pelo agente USSD nativo; esta consulta não reserva tarefas.'} fields={[]} actionLabel={'Consultar pedidos'} onAction={()=>api.orders()}/><TouchableOpacity style={s.button} onPress={refresh}><Text style={s.buttonText}>Consultar estado do agente USSD</Text></TouchableOpacity>{agent?<Text style={s.status}>{humanValue(agent)}</Text>:null}</View>}
const s=StyleSheet.create({page:{gap:10},button:{backgroundColor:'#203440',padding:14,borderRadius:10,marginHorizontal:18,alignItems:'center'},buttonText:{color:'#fff',fontWeight:'800'},status:{color:'#cbd5e1',padding:18,fontSize:12}});
