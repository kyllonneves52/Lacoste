import React, { useEffect, useState, useCallback } from 'react';
import { View, Text, ScrollView, Pressable, TextInput, Linking, Platform } from 'react-native';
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
  const [status, setStatus] = useState<any>(null);
  const [history, setHistory] = useState<any[]>([]);
  const [localHits, setLocalHits] = useState<any[] | null>(null);
  const fb = (t: string, e = false) => { setMsg(t); setErr(e); };

  const refreshNative = useCallback(async () => {
    try {
      const st = typeof Native?.getSmsConfig === 'function'
        ? await nativeCall('getSmsConfig')
        : await nativeCall('getServiceStatus');
      setStatus(st || {});
      setResult(humanValue(st));
    } catch (e: any) {
      setStatus((p: any) => ({ ...(p || {}), lastError: e?.message || String(e) }));
    }
    try {
      if (typeof Native?.getSmsHistory === 'function') {
        const h = await nativeCall('getSmsHistory');
        setHistory(Array.isArray(h) ? h.slice(-40).reverse() : []);
      }
    } catch (_) {}
  }, []);

  async function loadPending() {
    try {
      const token = await AsyncStorage.getItem('device_token');
      const id = String((Native?.getAndroidId ? await Native.getAndroidId() : null) || Application.androidId || '');
      if (!token || !id) { setPending([]); return; }
      const response = await fetch(API_BASE_URL + '/v1/device/payment-queue', {
        headers: { Authorization: `Bearer ${token}`, 'x-android-id': id, Accept: 'application/json' }
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok) {
        if (response.status === 404) {
          fb('API respondeu HTTP 404 nesta rota. Confirma a URL base e que a API está actualizada.', true);
        }
        throw new Error(data.message || data.error || 'Falha ao consultar pagamentos.');
      }
      setPending(Array.isArray(data.items) ? data.items : []);
    } catch (e: any) {
      fb(e?.message || 'Não foi possível atualizar pagamentos.', true);
    }
  }

  useEffect(() => {
    (async () => {
      const saved = await AsyncStorage.getItem('sms_token');
      if (saved) setSmsToken(saved);
      await refreshNative();
      await loadPending();
    })();
  }, [refreshNative]);

  const permOk = status?.smsPermission !== false && status?.hasSmsPermission !== false;
  const tokenOk = !!(smsToken && smsToken.length >= 8) || status?.hasApiKey === true;
  const batteryOk = status?.batteryUnrestricted !== false && status?.ignoreBatteryOptimizations !== false;
  const http404 = Number(status?.lastHttpStatus) === 404;

  function localSearch() {
    const q = receiptId.trim().toUpperCase().replace(/\s+/g, '');
    if (!q) { setLocalHits(null); return; }
    const hits = history.filter((h) => {
      const text = String(h?.body || h?.text || h?.sms_text || '').toUpperCase();
      const id = String(h?.paymentId || h?.payment_id || h?.id || '').toUpperCase();
      return id.includes(q) || text.includes(q);
    });
    setLocalHits(hits);
    fb(`${hits.length} resultado(s) locais`);
  }

  return (
    <View style={L.root}>
      <Header subtitle="SMS e pagamentos" />
      <ScrollView contentContainerStyle={L.scroll} keyboardShouldPersistTaps="handled">
        <MoreMenu />

        <Text style={L.section}>Estado do verificador</Text>
        <View style={L.card}>
          <Text style={{ color: permOk ? '#1a7f37' : '#b42318', fontWeight: '700', marginBottom: 6 }}>
            {permOk ? '✅' : '❌'} Permissão de SMS
          </Text>
          {!permOk && (
            <Pressable style={L.btnPrimary} onPress={async () => {
              try {
                if (typeof Native?.requestSmsPermission === 'function') {
                  const r = await nativeCall('requestSmsPermission');
                  fb(r?.granted ? 'Permissão concedida' : 'Permissão recusada — activa nas Definições');
                } else {
                  Linking.openSettings();
                  fb('Abre Definições e concede SMS a este app');
                }
                await refreshNative();
              } catch (e: any) { fb(e?.message || String(e), true); }
            }}><Text style={L.btnPrimaryT}>PEDIR PERMISSÃO SMS</Text></Pressable>
          )}

          <Text style={{ color: tokenOk ? '#1a7f37' : '#b42318', fontWeight: '700', marginTop: 10, marginBottom: 6 }}>
            {tokenOk ? '✅' : '❌'} Token SMS guardado
          </Text>

          <Text style={{ color: batteryOk ? '#1a7f37' : '#b42318', fontWeight: '700', marginTop: 10, marginBottom: 6 }}>
            {batteryOk ? '✅' : '❌'} Bateria sem restrições
          </Text>
          {!batteryOk && (
            <Pressable style={L.btn} onPress={async () => {
              try {
                if (typeof Native?.requestBatteryUnrestricted === 'function') {
                  await nativeCall('requestBatteryUnrestricted');
                } else {
                  Linking.openSettings();
                }
                fb('Nas Definições: Sem restrições / Não otimizar para este app');
                await refreshNative();
              } catch (e: any) { fb(e?.message || String(e), true); }
            }}><Text style={L.btnT}>ABRIR DEFINIÇÕES DE BATERIA</Text></Pressable>
          )}

          <Text style={{ color: http404 ? '#b42318' : '#1a7f37', fontWeight: '700', marginTop: 10 }}>
            {http404 ? '❌ API respondeu HTTP 404 — confirma URL' : '✅ Rota API (última chamada)'}
          </Text>
          {status?.lastError ? (
            <Text style={{ color: '#b42318', marginTop: 8 }} selectable>Último erro: {String(status.lastError)}</Text>
          ) : null}
        </View>

        <Text style={L.section}>Token SMS (do bot .associarsms / .associardispositivo)</Text>
        <View style={L.card}>
          <TextInput
            style={L.input}
            value={smsToken}
            onChangeText={setSmsToken}
            placeholder="Cola o token SMS aqui"
            placeholderTextColor="#555"
            autoCapitalize="none"
          />
          <Pressable style={L.btnPrimary} onPress={async () => {
            try {
              if (smsToken.trim().length < 8) throw new Error('Token demasiado curto');
              await AsyncStorage.setItem('sms_token', smsToken.trim());
              const base = (await AsyncStorage.getItem('api_url')) || API_BASE_URL;
              const url = String(base).replace(/\/$/, '') + '/api/recibo';
              await nativeCall('configureSms', JSON.stringify({
                url,
                apiKey: smsToken.trim(),
                mode,
                // Guardar token = activar recepção. enabled || paymentEnabled activa o receiver.
                enabled: true,
                paymentEnabled: true,
                backgroundEnabled: true,
                wakeOnSms: true,
                wakeOnWebhook: true,
                consentVersion: 1
              }));
              fb('Token SMS guardado. Mantém o app em segundo plano.');
              await refreshNative();
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnPrimaryT}>GUARDAR TOKEN SMS NESTE CELULAR</Text></Pressable>

          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => {
            try {
              const r = await api.registerSmsDevice();
              if (r?.token) {
                setSmsToken(r.token);
                await AsyncStorage.setItem('sms_token', r.token);
              }
              fb('Dispositivo SMS registado na API');
              await refreshNative();
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnT}>REGISTAR DISPOSITIVO SMS NA API</Text></Pressable>

          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => {
            try {
              await nativeCall('kickSmsQueue');
              fb('Fila processada');
              await refreshNative();
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnT}>PROCESSAR FILA PENDENTE</Text></Pressable>
        </View>

        <Text style={L.section}>Pagamentos pendentes na API ({pending.length})</Text>
        <Pressable style={L.btn} onPress={loadPending}><Text style={L.btnT}>ATUALIZAR PAGAMENTOS</Text></Pressable>
        {pending.length
          ? pending.map((p, i) => (
            <View key={String(p.id || i)} style={L.card}>
              <Text style={L.cardTitle}>{p.payment_id || p.id || 'Pagamento'}</Text>
              <Text style={L.kvL}>{p.status || 'waiting_verification'} · {String(p.value_mt ?? p.amount ?? '—')} MT</Text>
            </View>
          ))
          : <Text style={L.kvL}>Sem pagamentos pendentes na API.</Text>}

        <Text style={L.section}>Pesquisa local de ID (neste celular)</Text>
        <View style={L.card}>
          <Text style={L.kvL}>A pesquisa é feita nos SMS já recebidos neste aparelho — não na API.</Text>
          <TextInput
            style={L.input}
            value={receiptId}
            onChangeText={setReceiptId}
            placeholder="ID ou parte do texto do SMS"
            placeholderTextColor="#555"
            autoCapitalize="characters"
          />
          <Pressable style={L.btnPrimary} onPress={localSearch}>
            <Text style={L.btnPrimaryT}>PESQUISAR LOCALMENTE</Text>
          </Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => {
            try {
              const r = await api.searchReceipt(receiptId.trim());
              setResult(humanValue(r));
              fb('Pesquisa API concluída');
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnT}>PESQUISAR TAMBÉM NA API</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={() => { setReceiptId(''); setResult(''); setLocalHits(null); }}>
            <Text style={L.btnT}>LIMPAR PESQUISA</Text>
          </Pressable>
          {localHits && (
            <View style={{ marginTop: 8 }}>
              <Text style={L.kvL}>{localHits.length} resultado(s) locais</Text>
              {localHits.map((h, i) => (
                <View key={i} style={{ marginTop: 6 }}>
                  <Text style={L.cardTitle}>{h.paymentId || h.payment_id || h.id || 'SMS'}</Text>
                  <Text style={L.kvL} selectable>{h.body || h.text || h.sms_text || humanValue(h)}</Text>
                </View>
              ))}
            </View>
          )}
          {result ? <Text style={{ color: '#9e9e9e', fontSize: 11, marginTop: 8 }} selectable>{result}</Text> : null}
        </View>

        <Text style={L.section}>SMS recebidos neste celular ({history.length})</Text>
        <Pressable style={L.btn} onPress={refreshNative}><Text style={L.btnT}>ATUALIZAR LISTA LOCAL</Text></Pressable>
        {history.length === 0
          ? <Text style={L.kvL}>Ainda não há SMS capturados. Concede permissão e mantém o serviço activo.</Text>
          : history.map((h, i) => (
            <View key={i} style={L.card}>
              <Text style={L.cardTitle}>{h.paymentId || h.payment_id || h.sender || h.from || 'SMS'}</Text>
              <Text style={L.kvL} selectable numberOfLines={6}>{h.body || h.text || h.sms_text || humanValue(h)}</Text>
            </View>
          ))}

        <Pressable style={L.btn} onPress={async () => {
          try { await nativeCall('clearSmsHistory'); setHistory([]); fb('Histórico limpo'); }
          catch (e: any) { fb(e?.message || String(e), true); }
        }}><Text style={L.btnT}>LIMPAR HISTÓRICO CONCLUÍDO</Text></Pressable>

        {msg ? <Text style={err ? L.statusErr : L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
