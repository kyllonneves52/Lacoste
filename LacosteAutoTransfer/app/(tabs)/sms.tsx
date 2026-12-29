import React, { useEffect, useState, useCallback } from 'react';
import { View, Text, ScrollView, Pressable, TextInput, Linking, Platform, PermissionsAndroid , ToastAndroid } from 'react-native';
// ToastAndroid used for SMS action feedback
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


function toastFb(msg: string, isError = false) {
  try {
    if (Platform.OS === 'android' && ToastAndroid) {
      ToastAndroid.show(String(msg || ''), ToastAndroid.SHORT);
    }
  } catch {}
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
  const [capabilities, setCapabilities] = useState<string[]>([]);
  const [permReceive, setPermReceive] = useState<boolean | null>(null);
  const [permRead, setPermRead] = useState<boolean | null>(null);
  const fb = (t: string, e = false) => {
    try { toastFb(String(t||''), !!e = false); } catch {}
 setMsg(t); setErr(e); };

  async function refreshPermissions() {
    if (Platform.OS !== 'android') return;
    try {
      const r = await PermissionsAndroid.check(PermissionsAndroid.PERMISSIONS.RECEIVE_SMS);
      setPermReceive(!!r);
    } catch { setPermReceive(false); }
    try {
      const r = await PermissionsAndroid.check(PermissionsAndroid.PERMISSIONS.READ_SMS as any);
      setPermRead(!!r);
    } catch {
      try {
        // fallback via native status
        const st: any = status;
        setPermRead(!!(st?.readSmsPermission));
      } catch { setPermRead(false); }
    }
  }

  async function requestAllSmsPermissions() {
    if (Platform.OS !== 'android') return;
    try {
      const result = await PermissionsAndroid.requestMultiple([
        PermissionsAndroid.PERMISSIONS.RECEIVE_SMS,
        PermissionsAndroid.PERMISSIONS.READ_SMS as any,
      ]);
      setPermReceive(result['android.permission.RECEIVE_SMS'] === PermissionsAndroid.RESULTS.GRANTED);
      setPermRead(result['android.permission.READ_SMS'] === PermissionsAndroid.RESULTS.GRANTED);
      fb('Permissões actualizadas');
      await refreshNative();
    } catch (e: any) {
      try { await nativeCall('requestSmsPermission'); } catch (_) {}
      fb(e?.message || 'Abre Definições para conceder SMS', true);
    }
  }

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
    let alive = true;
    (async () => {
      const saved = await AsyncStorage.getItem('sms_token');
      if (saved) setSmsToken(saved);
      const caps = await AsyncStorage.getItem('token_capabilities');
      if (caps) { try { setCapabilities(JSON.parse(caps)); } catch (_) {} }
      if (alive) {
        await refreshPermissions();
        await refreshNative();
        await loadPending();
      }
    })();
    // Actualiza lista local sozinha (polling nativo + histórico) a cada 2s
    const timer = setInterval(() => {
      if (!alive) return;
      refreshNative().catch(() => {});
    }, 2000);
    // Revalidação leve do token a cada 5 min (1 pedido)
    const revalidateToken = async () => {
      try {
        const tok = (await AsyncStorage.getItem('sms_token')) || '';
        if (!tok || tok.length < 8) return;
        const v: any = await api.validateToken(tok);
        if (v?.expired || v?.ok === false) {
          await AsyncStorage.setItem('token_expired_flag', '1');
          setErr(true);
          setMsg('Token expirado — associa outra vez no bot');
          try {
            await nativeCall('configureSms', JSON.stringify({
              enabled: false, paymentEnabled: false, backgroundEnabled: false
            }));
          } catch (_) {}
        } else {
          await AsyncStorage.removeItem('token_expired_flag');
          if (Array.isArray(v?.capabilities)) {
            await AsyncStorage.setItem('token_capabilities', JSON.stringify(v.capabilities));
            setCapabilities(v.capabilities);
          }
        }
      } catch (_) { /* API inacessível: manter modo */ }
    };
    revalidateToken();
    const timer5 = setInterval(() => { if (alive) revalidateToken(); }, 5 * 60 * 1000);
    return () => { alive = false; clearInterval(timer); clearInterval(timer5); };
  }, [refreshNative]);

  const receiveOk = permReceive !== null ? permReceive : (status?.receiveSmsPermission ?? status?.smsPermission) !== false;
  const readOk = permRead !== null ? permRead : status?.readSmsPermission === true;
  const permOk = receiveOk && readOk;
  const tokenOk = !!(status?.tokenGuardado || status?.hasApiKey) || !!(smsToken && smsToken.length >= 8);
  const batteryOk = status?.batteryUnrestricted !== false && status?.ignoreBatteryOptimizations !== false;
  const http404 = Number(status?.lastHttpStatus) === 404;
  const inboxErr = status?.inboxError || '';
  const modeLabel = (() => {
    const c = capabilities.length ? capabilities : (() => { try { return JSON.parse(String('[]')); } catch { return []; } })();
    if (c.includes('sms') && c.includes('transfer')) return 'SMS + TRANSFERÊNCIA';
    if (c.includes('sms')) return 'SÓ SMS';
    if (c.includes('transfer')) return 'SÓ TRANSFERÊNCIA';
    return capabilities.length ? capabilities.join('+') : '—';
  })();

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
          <Text style={{ color: '#cfe3cf', fontWeight: '700', marginBottom: 4 }}>MODO: {modeLabel}</Text>
          {(status?.tokenExpired || msg.includes('Token expirado')) ? (
            <Text style={{ color: '#b42318', fontWeight: '800', marginBottom: 6 }}>
              ⛔ Token expirado — associa outra vez no bot
            </Text>
          ) : null}
          <Text style={{ color: receiveOk ? '#1a7f37' : '#b42318', fontWeight: '700' }}>
            {receiveOk ? '✅' : '❌'} RECEIVE_SMS (receber)
          </Text>
          <Text style={{ color: readOk ? '#1a7f37' : '#b42318', fontWeight: '700', marginBottom: 6 }}>
            {readOk ? '✅' : '❌'} READ_SMS (ler caixa de entrada)
          </Text>
          {inboxErr ? (
            <Text style={{ color: '#b42318', marginBottom: 6 }}>⚠️ {inboxErr}</Text>
          ) : null}
          <Text style={{ color: tokenOk ? '#1a7f37' : '#b42318', fontWeight: '700' }}>
            {tokenOk ? '✅' : '❌'} Token guardado (não mostrado)
          </Text>
          <Text style={{ color: '#9bb89b', marginBottom: 6 }} selectable>
            URL: {status?.url || '—'}
          </Text>
          {(!receiveOk || !readOk) && (
            <Pressable style={L.btnPrimary} onPress={requestAllSmsPermissions}>
              <Text style={L.btnT}>PEDIR PERMISSÕES SMS</Text>
            </Pressable>
          )}
          <Pressable style={[L.btn, { marginTop: 6 }]} onPress={async () => {
            try {
              const tok = (smsToken || (await AsyncStorage.getItem('sms_token')) || '').trim();
              if (!tok) { fb('Guarda o token SMS primeiro', true); return; }
              const r: any = await api.validateToken(tok);
              const caps = Array.isArray(r?.capabilities) ? r.capabilities : [];
              let modo = '—';
              if (caps.includes('sms') && caps.includes('transfer')) modo = 'SMS + TRANSFERÊNCIA';
              else if (caps.includes('sms')) modo = 'SÓ SMS';
              else if (caps.includes('transfer')) modo = 'SÓ TRANSFERÊNCIA';
              setResult(humanValue(r));
              if (r?.ok) fb('Ligação OK, modo: ' + modo);
              else fb(r?.message || 'Token recusado', true);
            } catch (e: any) {
              fb('Teste ligação: ' + (e?.message || String(e)), true);
            }
          }}><Text style={L.btnT}>TESTAR LIGAÇÃO À API</Text></Pressable>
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
              secureTextEntry={tokenOk}
              placeholder={tokenOk ? '•••• token guardado' : 'Cola o token SMS aqui'}
            onChangeText={setSmsToken}
            placeholder="Cola o token SMS aqui"
            placeholderTextColor="#555"
            autoCapitalize="none"
          />
          <Pressable style={L.btnPrimary} onPress={async () => {
            try {
              if (smsToken.trim().length < 8) throw new Error('Token demasiado curto');
              // Validar token e capabilities antes de activar serviços
              let caps: string[] = ['sms'];
              try {
                const v: any = await api.validateToken(smsToken.trim());
                caps = Array.isArray(v?.capabilities) ? v.capabilities : ['sms'];
                if (v?.expired) throw new Error('Token expirado');
              } catch (ve: any) {
                // API inacessível: manter último modo se já havia caps
                const prev = await AsyncStorage.getItem('token_capabilities');
                if (prev) {
                  try { caps = JSON.parse(prev); } catch { caps = ['sms']; }
                  fb('API inacessível — mantido último modo: ' + caps.join('+'), true);
                } else {
                  throw ve;
                }
              }
              // Não rebaixar celular completo para só-SMS sem confirmação
              const prevCapsRaw = await AsyncStorage.getItem('token_capabilities');
              let prevCaps: string[] = [];
              try { prevCaps = prevCapsRaw ? JSON.parse(prevCapsRaw) : []; } catch {}
              const wasFull = prevCaps.includes('sms') && prevCaps.includes('transfer');
              const nowOnlySms = caps.includes('sms') && !caps.includes('transfer');
              if (wasFull && nowOnlySms) {
                fb('Este celular já tem token COMPLETO (SMS+TRANSFER). Token só-SMS não substitui sem confirmação. Mantém o modo actual.', true);
                return;
              }
              await AsyncStorage.setItem('sms_token', smsToken.trim());
              await AsyncStorage.setItem('token_capabilities', JSON.stringify(caps));
              setCapabilities(caps);
              const base = (await AsyncStorage.getItem('api_url')) || API_BASE_URL;
              const url = String(base).replace(/\/$/, '') + '/api/recibo';
              const wantSms = caps.includes('sms');
              await nativeCall('configureSms', JSON.stringify({
                url,
                apiKey: smsToken.trim(),
                mode,
                enabled: wantSms,
                paymentEnabled: wantSms,
                backgroundEnabled: wantSms,
                wakeOnSms: wantSms,
                wakeOnWebhook: wantSms,
                consentVersion: 1
              }));
              fb(wantSms
                ? ('Token guardado. MODO: ' + (caps.includes('transfer') ? 'SMS + TRANSFERÊNCIA' : 'SÓ SMS'))
                : 'Token sem capability SMS — polling SMS OFF');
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
              const r: any = await api.searchReceipt(receiptId.trim());
              const estado = r?.estado || r?.receipt?.status || '—';
              setResult(
                `ID: ${r?.id || receiptId}\n` +
                `Estado: ${estado}\n` +
                `SMS: ${r?.smsRecebido ? 'sim' : 'não'} · Comprovante: ${r?.comprovanteRecebido ? 'sim' : 'não'}\n` +
                `Valor SMS: ${r?.valorSms ?? '—'} · Operadora: ${r?.operadora ?? '—'}\n` +
                `Expira: ${r?.expiraEm ?? '—'}\n` +
                humanValue(r)
              );
              fb(`Estado: ${estado}`);
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnT}>PESQUISAR NA API (transação)</Text></Pressable>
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
          : history.map((h: any, i: number) => {
            const st = String(h.deliveryStatus || h.status || 'LOCAL').toUpperCase();
            const stLabel =
              st === 'SENT' ? '✅ enviado' :
              st === 'PENDING' || st === 'SENDING' ? '⏳ pendente' :
              st === 'RETRY' ? '🔄 a tentar outra vez' :
              st === 'FAILED' ? '❌ falhado' :
              st === 'LOCAL' ? '📱 local' : st;
            const err = h.lastError || h.last_error || '';
            const http = h.lastHttp || h.last_http;
            return (
              <View key={String(h.id || i)} style={L.card}>
                <Text style={L.cardTitle}>{h.sender || h.from || 'SMS'} · {stLabel}</Text>
                {err ? <Text style={{ color: '#b42318', fontSize: 12 }} selectable>Erro: {err}{http ? ` (HTTP ${http})` : ''}</Text> : null}
                <Text style={L.kvL} selectable numberOfLines={6}>{h.body || h.text || h.sms_text || humanValue(h)}</Text>
              </View>
            );
          })}

        <Pressable style={L.btn} onPress={async () => {
          try { await nativeCall('clearSmsHistory'); setHistory([]); fb('Histórico limpo'); }
          catch (e: any) { fb(e?.message || String(e), true); }
        }}><Text style={L.btnT}>LIMPAR HISTÓRICO CONCLUÍDO</Text></Pressable>

        {msg ? <Text style={err ? L.statusErr : L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
