import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, Pressable, TextInput } from 'react-native';
import { requireNativeModule } from 'expo-modules-core';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';
import AsyncStorage from '@react-native-async-storage/async-storage';
import * as Application from 'expo-application';
import { API_BASE_URL } from '../../src/api';
import { humanValue } from '../../src/format';
import { api } from '../../src/api';

const Native: any = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

function nativeCall(name: string, ...args: any[]) {
  const fn = Native?.[name];
  if (typeof fn !== 'function') throw new Error(`Função nativa ${name} indisponível. Recompila o APK com o módulo MozUssd atualizado.`);
  return fn(...args);
}

export default function SmsScreen() {
  const [mode, setMode] = useState('todos');
  const [receiptId, setReceiptId] = useState('');
  const [smsToken, setSmsToken] = useState('');
  const [result, setResult] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState(false);
  const [pending, setPending] = useState<any[]>([]);
  const fb = (t: string, e = false) => { setMsg(t); setErr(e); };

  async function loadPending() {
    try {
      const token = await AsyncStorage.getItem('device_token');
      const id = String((Native?.getAndroidId ? await Native.getAndroidId() : null) || Application.androidId || '');
      if (!token || !id) { setPending([]); return; }
      const response = await fetch(API_BASE_URL + '/v1/device/payment-queue', { headers: { Authorization: `Bearer ${token}`, 'x-android-id': id, Accept: 'application/json' } });
      const data = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(data.message || data.error || 'Falha ao consultar pagamentos.');
      setPending(Array.isArray(data.items) ? data.items : []);
    } catch (e: any) { fb(e?.message || 'Não foi possível atualizar pagamentos.', true); }
  }

  useEffect(() => { loadPending(); (async () => { try { const st = typeof Native?.getSmsConfig === 'function' ? await nativeCall('getSmsConfig') : await nativeCall('getServiceStatus'); setResult(humanValue(st)); } catch {} })(); }, []);

  return (
    <View style={L.root}>
      <Header subtitle="SMS e pagamentos" />
      <ScrollView contentContainerStyle={L.scroll} keyboardShouldPersistTaps="handled">
        <MoreMenu />
        <Text style={L.h1}>SMS e verificação de pagamentos</Text>
        <View style={L.card}>
          <View style={[L.row, { flexWrap: 'wrap' }]}>
            {['off', 'voda', 'mov', 'todos'].map((m) => (
              <Pressable key={m} style={[L.chip, mode === m && L.chipOn]} onPress={() => setMode(m)}>
                <Text style={[L.chipT, mode === m && L.chipTOn]}>{m.toUpperCase()}</Text>
              </Pressable>
            ))}
          </View>
          <Pressable style={[L.btnPrimary, { marginTop: 8 }]} onPress={async () => {
            try { await nativeCall('configureSms', JSON.stringify({ mode, enabled: mode !== 'off' })); fb('Config SMS guardada'); }
            catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnPrimaryT}>GUARDAR CONFIGURAÇÃO SMS</Text></Pressable>
          <Text style={L.label}>Token partilhado do grupo (recebido no .associardispositivo / .associarsms)</Text>
          <TextInput style={L.input} value={smsToken} onChangeText={setSmsToken} placeholder="Cola aqui o token do dispositivo" placeholderTextColor="#666" autoCapitalize="none" />
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => {
            try {
              if (smsToken.trim().length < 16) throw new Error('Cola o token completo enviado pelo bot.');
              await nativeCall('configureSms', JSON.stringify({ url: API_BASE_URL.replace(/\/$/, '') + '/api/recibo', apiKey: smsToken.trim(), mode, enabled: false, paymentEnabled: mode !== 'off', backgroundEnabled: true, wakeOnSms: true, wakeOnWebhook: true }));
              fb('Token SMS guardado. Ativa a receção SMS e confirma as permissões.');
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnT}>GUARDAR TOKEN SMS NESTE CELULAR</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => {
            try { await nativeCall('kickSmsQueue'); fb('Fila processada'); }
            catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnT}>PROCESSAR FILA PENDENTE</Text></Pressable>
        </View>
        <Text style={L.section}>Pagamentos pendentes na API ({pending.length})</Text>
        <Pressable style={L.btn} onPress={loadPending}><Text style={L.btnT}>ATUALIZAR PAGAMENTOS</Text></Pressable>
        {pending.length ? pending.map((p, i) => <View key={String(p.id || i)} style={L.card}><Text style={L.cardTitle}>{p.payment_id || p.id || 'Pagamento'}</Text><Text style={L.kvL}>{p.status || 'Pendente'} · {String(p.value_mt ?? '—')} MT</Text></View>) : <Text style={L.kvL}>Sem pagamentos pendentes na API.</Text>}
        <Text style={L.section}>Pesquisar comprovativo por ID</Text>
        <View style={L.card}>
          <TextInput style={L.input} value={receiptId} onChangeText={setReceiptId} placeholder="ID comprovativo" placeholderTextColor="#555" />
          <Pressable style={L.btnPrimary} onPress={async () => {
            try {
              const r = await api.searchReceipt(receiptId.trim());
              setResult(humanValue(r));
              fb('Pesquisa concluída');
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnPrimaryT}>PESQUISAR</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={() => { setReceiptId(''); setResult(''); }}><Text style={L.btnT}>LIMPAR PESQUISA</Text></Pressable>
          {result ? <Text style={{ color: '#9e9e9e', fontSize: 11, marginTop: 8 }} selectable>{result}</Text> : null}
        </View>
        <Pressable style={L.btn} onPress={async () => {
          try { await nativeCall('clearSmsHistory'); fb('Histórico limpo'); }
          catch (e: any) { fb(e?.message || String(e), true); }
        }}><Text style={L.btnT}>LIMPAR HISTÓRICO CONCLUÍDO</Text></Pressable>
        {msg ? <Text style={err ? L.statusErr : L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
