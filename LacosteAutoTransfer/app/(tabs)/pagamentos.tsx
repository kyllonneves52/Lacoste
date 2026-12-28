import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, Pressable, TextInput } from 'react-native';
import { requireNativeModule } from 'expo-modules-core';
import AsyncStorage from '@react-native-async-storage/async-storage';
import * as Application from 'expo-application';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';
import { humanValue } from '../../src/format';
import { api, API_BASE_URL } from '../../src/api';

const Native: any = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

function nativeCall(name: string, ...args: any[]) {
  const fn = Native?.[name];
  if (typeof fn !== 'function') throw new Error(`Função nativa ${name} indisponível. Recompila o APK com o módulo MozUssd atualizado.`);
  return fn(...args);
}

export default function Pagamentos() {
  const [id, setId] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState(false);
  const [hist, setHist] = useState('—');
  const [pending, setPending] = useState<any[]>([]);
  const fb = (t: string, e = false) => { setMsg(t); setErr(e); };

  async function atualizarPendentes() {
    try {
      const token = await AsyncStorage.getItem('device_token');
      const id = String((Native?.getAndroidId ? await Native.getAndroidId() : null) || Application.androidId || '');
      if (!token || !id) throw new Error('Dispositivo não ativado.');
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), 30000);
      let response: Response;
      try {
        response = await fetch(API_BASE_URL + '/v1/device/payment-queue', { headers: { Authorization: `Bearer ${token}`, 'x-android-id': id, Accept: 'application/json' }, signal: controller.signal });
      } finally { clearTimeout(timer); }
      const data = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(`${data.message || data.error || 'Falha ao consultar pagamentos.'} (rota: GET /v1/device/payment-queue, HTTP ${response.status})`);
      setPending(Array.isArray(data.items) ? data.items : []);
      fb('Pagamentos atualizados.');
    } catch (e: any) { fb(e?.message || String(e), true); }
  }

  useEffect(() => { atualizarPendentes(); (async () => { try { const h = await nativeCall('getSmsHistory'); setHist(humanValue(h)); } catch {} })(); }, []);

  return (
    <View style={L.root}>
      <Header subtitle="Sistema de pagamentos" />
      <ScrollView contentContainerStyle={L.scroll} keyboardShouldPersistTaps="handled">
        <MoreMenu />
        <Text style={L.h1}>Sistema de pagamentos</Text>
        <View style={L.card}>
          <Pressable style={L.btnPrimary} onPress={async () => { try { const r = await api.registerSmsDevice(); if (r?.token) await nativeCall('configureSms', JSON.stringify({ url: API_BASE_URL.replace(/\/$/, '') + '/api/recibo', apiKey: r.token, mode: 'todos', enabled: false, paymentEnabled: true, backgroundEnabled: true, wakeOnSms: true, wakeOnWebhook: true })); fb('Dispositivo SMS registado na API e configurado neste celular. ' + (r?.message || '')); } catch (e: any) { fb(e?.message || String(e), true); } }}><Text style={L.btnPrimaryT}>REGISTAR DISPOSITIVO SMS</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => { try { await nativeCall('kickSmsQueue'); fb('Fila processada'); } catch (e: any) { fb(e?.message || String(e), true); } }}><Text style={L.btnT}>PROCESSAR FILA</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => {
            try {
              const st = typeof Native?.getServiceStatus === 'function' ? await nativeCall('getServiceStatus') : await nativeCall('getStatus');
              setHist(humanValue(st));
              fb('Estado atualizado');
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnT}>ATUALIZAR ESTADO</Text></Pressable>
        </View>
        <Text style={L.section}>Fila real de pagamentos ({pending.length})</Text>
        <Pressable style={L.btn} onPress={atualizarPendentes}><Text style={L.btnT}>ATUALIZAR FILA DA API</Text></Pressable>
        {pending.length ? pending.map((p, i) => <View key={String(p.id || i)} style={L.card}><Text style={L.cardTitle}>{p.payment_id || p.id || 'Pagamento'}</Text><Text style={L.kvL}>{p.status || 'Pendente'} · {String(p.value_mt ?? '—')} MT</Text></View>) : <Text style={L.kvL}>Sem pagamentos pendentes carregados. Toca em atualizar para consultar a API.</Text>}
        <Text style={L.section}>Comprovativo</Text>
        <View style={L.card}>
          <TextInput style={L.input} value={id} onChangeText={setId} placeholder="ID" placeholderTextColor="#555" />
          <Pressable style={L.btnPrimary} onPress={async () => {
            try {
              const r = await api.searchReceipt(id.trim());
              setHist(humanValue(r));
              fb('Pesquisa OK');
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnPrimaryT}>PESQUISAR COMPROVATIVO</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => {
            try {
              const h = await nativeCall('getSmsHistory');
              setHist(humanValue(h));
              fb('Histórico atualizado');
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnT}>ATUALIZAR HISTÓRICO</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => { try { await nativeCall('clearSmsHistory'); setHist('—'); fb('SMS concluídos limpos'); } catch (e: any) { fb(e?.message || String(e), true); } }}><Text style={L.btnT}>LIMPAR SMS CONCLUÍDOS</Text></Pressable>
          <Text style={{ color: '#9e9e9e', fontSize: 11, marginTop: 8 }} selectable>{hist}</Text>
        </View>
        {msg ? <Text style={err ? L.statusErr : L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
