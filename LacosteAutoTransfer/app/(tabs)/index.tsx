import React, { useEffect, useState } from 'react';
import { View, Text, StyleSheet, ScrollView, Pressable, Alert } from 'react-native';
import { useRouter } from 'expo-router';
import { requireNativeModule } from 'expo-modules-core';
import * as Application from 'expo-application';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { Header } from '../../src/ui';

const Native = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

export default function Painel() {
  const [licDays, setLicDays] = useState(0);
  const [licExp, setLicExp] = useState('');
  useEffect(() => {
    getLocalSession().then((s) => {
      setLicDays(s.daysLeft || 0);
      setLicExp(s.expiresAt || '');
    });
  }, []);

  const router = useRouter();
  const [status, setStatus] = useState<any>(null);
  const [deviceId, setDeviceId] = useState('');

  useEffect(() => {
    (async () => {
      setDeviceId(String(Application.androidId || ''));
      try {
        if (Native?.getServiceStatus) setStatus(await Native.getServiceStatus());
        else if (Native?.getStatus) setStatus(await Native.getStatus());
      } catch {}
    })();
  }, []);

  return (
    <View style={s.root}>
      <Header />
      {/* dias licença */}
      <Text style={s.title}>Painel</Text>
      <ScrollView contentContainerStyle={s.content} showsVerticalScrollIndicator={false}>
        <View style={s.stats}>
          <View style={s.stat}><Text style={s.statNum}>0</Text><Text style={s.statLbl}>Vendas hoje</Text></View>
          <View style={s.stat}><Text style={s.statNum}>0</Text><Text style={s.statLbl}>SMS enviados</Text></View>
          <View style={s.stat}><Text style={s.statNum}>—</Text><Text style={s.statLbl}>Saldo SIM</Text></View>
          <View style={s.stat}><Text style={[s.statNum, { color: '#4caf50' }]}>Online</Text><Text style={s.statLbl}>Estado</Text></View>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Conta / Dispositivo</Text>
          <Text style={s.sub}>ID Android deste aparelho. Envie ao gestor para associação.</Text>
          <View style={s.row}><Text style={s.rowL}>ID</Text><Text style={s.rowV} selectable>{deviceId || '…'}</Text></View>
          <View style={s.div} />
          <View style={s.row}><Text style={s.rowL}>Serviço</Text><Text style={s.rowV}>{status ? 'Ligado' : 'A verificar…'}</Text></View>
          <Pressable style={s.btn} onPress={() => router.push('/(tabs)/config')}><Text style={s.btnT}>ABRIR CONFIGURAÇÕES</Text></Pressable>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Atalhos</Text>
          <Pressable style={s.listItem} onPress={() => router.push('/(tabs)/operacoes')}>
            <Text style={s.listIcon}>⇄</Text>
            <View style={{ flex: 1 }}><Text style={s.listT}>Operações USSD</Text><Text style={s.listS}>Permissões e testes</Text></View>
            <Text style={s.arrow}>›</Text>
          </Pressable>
          <Pressable style={s.listItem} onPress={() => router.push('/sms')}>
            <Text style={s.listIcon}>💬</Text>
            <View style={{ flex: 1 }}><Text style={s.listT}>SMS nativo</Text><Text style={s.listS}>Fila e encaminhamento</Text></View>
            <Text style={s.arrow}>›</Text>
          </Pressable>
          <Pressable style={s.listItem} onPress={() => router.push('/automation')}>
            <Text style={s.listIcon}>⚙️</Text>
            <View style={{ flex: 1 }}><Text style={s.listT}>Automação remota</Text><Text style={s.listS}>Agente USSD + API</Text></View>
            <Text style={s.arrow}>›</Text>
          </Pressable>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Atividade recente</Text>
          <View style={s.empty}><Text style={s.emptyBig}>📋</Text><Text style={s.emptyT}>Sem atividade recente.</Text></View>
        </View>
      </ScrollView>
    </View>
  );
}

const s = StyleSheet.create({
  root: { flex: 1, backgroundColor: '#000' },
  title: { color: '#fff', fontSize: 26, fontWeight: '800', paddingHorizontal: 16, paddingBottom: 10 },
  content: { paddingHorizontal: 16, paddingBottom: 30, gap: 12 },
  stats: { flexDirection: 'row', flexWrap: 'wrap', gap: 10 },
  stat: { width: '47%', backgroundColor: '#111', borderWidth: 1, borderColor: '#222', borderRadius: 12, padding: 14, alignItems: 'center' },
  statNum: { color: '#fff', fontSize: 20, fontWeight: '800' },
  statLbl: { color: '#888', fontSize: 11, marginTop: 4 },
  card: { backgroundColor: '#111', borderWidth: 1, borderColor: '#222', borderRadius: 16, padding: 16 },
  cardTitle: { color: '#fff', fontSize: 16, fontWeight: '700', marginBottom: 8 },
  sub: { color: '#999', fontSize: 13, lineHeight: 19, marginBottom: 10 },
  row: { flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 10 },
  rowL: { color: '#ccc', fontSize: 14 },
  rowV: { color: '#888', fontSize: 13, maxWidth: '60%' },
  div: { height: 1, backgroundColor: '#222' },
  btn: { marginTop: 12, backgroundColor: '#1f1f1f', borderWidth: 1, borderColor: '#333', borderRadius: 12, padding: 13, alignItems: 'center' },
  btnT: { color: '#fff', fontWeight: '700', fontSize: 13 },
  listItem: { flexDirection: 'row', alignItems: 'center', gap: 12, paddingVertical: 12, borderBottomWidth: 1, borderBottomColor: '#222' },
  listIcon: { fontSize: 18, width: 28, textAlign: 'center' },
  listT: { color: '#fff', fontSize: 14, fontWeight: '600' },
  listS: { color: '#888', fontSize: 12, marginTop: 2 },
  arrow: { color: '#666', fontSize: 18 },
  empty: { alignItems: 'center', paddingVertical: 28 },
  emptyBig: { fontSize: 36, marginBottom: 8 },
  emptyT: { color: '#888', fontSize: 13 },
});
