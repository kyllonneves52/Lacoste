import React, { useEffect, useState } from 'react';
import { View, Text, StyleSheet, ScrollView, Pressable, Alert, TextInput } from 'react-native';
import { useRouter } from 'expo-router';
import { requireNativeModule } from 'expo-modules-core';
import * as Application from 'expo-application';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { Header } from '../../src/ui';

const Native = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

export default function Painel() {
  const router = useRouter();
  const [status, setStatus] = useState<any>(null);
  const [deviceId, setDeviceId] = useState('');
  const [saldoInfo, setSaldoInfo] = useState<{estado:string; sim?:number; mb?:string; mt?:string; hora?:string} | null>(null);
  const [consultando, setConsultando] = useState(false);
  const [expirationHour, setExpirationHour] = useState('17:00');
  const [expirationDest, setExpirationDest] = useState('');
  const [autoSend, setAutoSend] = useState(false);
  const [novidades, setNovidades] = useState<{id:string;message:string;created_at?:string}[]>([]);
  const [showNovidades, setShowNovidades] = useState(false);
  const [expiraInfo, setExpiraInfo] = useState<string | null>(null);

  useEffect(() => {
    (async () => {
      setDeviceId(String(Application.androidId || ''));
      try {
        if (Native?.getServiceStatus) setStatus(await Native.getServiceStatus());
        else if (Native?.getStatus) setStatus(await Native.getStatus());
      } catch {}
      try {
        const token = await AsyncStorage.getItem('device_token');
        const id = String(Application.androidId || '');
        try {
          const exp = await AsyncStorage.getItem('license_expires_at');
          if (exp) {
            const dt = new Date(exp);
            const ms = dt.getTime() - Date.now();
            if (ms > 0) {
              const d = Math.floor(ms / 86400000);
              const h = Math.floor((ms % 86400000) / 3600000);
              setExpiraInfo(
                (d > 0 ? d + ' dia(s) e ' + h + 'h' : h + 'h') +
                ' · expira ' + dt.toLocaleString('pt-PT', { day: '2-digit', month: 'long', hour: '2-digit', minute: '2-digit' })
              );
            } else setExpiraInfo('Expirado — volta à ativação');
          }
        } catch {}
        if (token && id) {
          const { API_BASE_URL } = require('../../src/api');
          const h = { 'x-android-id': id, 'x-app-token': token, Accept: 'application/json' };
          try {
            const r = await fetch(API_BASE_URL + '/v1/device/expiration-config', { headers: h });
            const j = await r.json();
            if (j?.ok) {
              if (j.hour) setExpirationHour(j.hour);
              if (j.destination) setExpirationDest(j.destination);
              setAutoSend(!!j.autoSend);
            }
          } catch {}
          try {
            const r2 = await fetch(API_BASE_URL + '/v1/device/novidades', { headers: h });
            const j2 = await r2.json();
            if (j2?.ok && Array.isArray(j2.items)) setNovidades(j2.items);
          } catch {}
        }
      } catch {}
    })();
  }, []);


  async function salvarExpiracao() {
    try {
      const token = await AsyncStorage.getItem('device_token');
      const id = String(Application.androidId || deviceId || '');
      if (!token || !id) { Alert.alert('Ativação', 'Cole o token primeiro.'); return; }
      const { API_BASE_URL } = require('../../src/api');
      const r = await fetch(API_BASE_URL + '/v1/device/expiration-config', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'x-android-id': id, 'x-app-token': token },
        body: JSON.stringify({ hour: expirationHour.trim(), destination: expirationDest.trim(), autoSend }),
      });
      const j = await r.json();
      if (!j?.ok) throw new Error(j?.message || 'Falha');
      Alert.alert('Guardado', `Expiração ${expirationHour}` + (autoSend ? ' · auto-envio ON' : ''));
    } catch (e: any) {
      Alert.alert('Erro', e.message || String(e));
    }
  }

  async function consultarSaldo(simSlot: number = 1) {
    if (!Native?.consultBalance) {
      Alert.alert('Saldo', 'Função consultBalance não disponível neste build.');
      return;
    }
    setConsultando(true);
    setSaldoInfo({ estado: 'A consultar…', sim: simSlot, hora: new Date().toLocaleString('pt-PT') });
    try {
      const r = await Native.consultBalance(simSlot);
      const mb = r?.mb ?? r?.balanceMb ?? r?.saldoMb ?? r?.balance;
      const mt = r?.mt ?? r?.balanceMt ?? r?.saldoMt ?? r?.credit;
      const estado = r?.error ? ('erro: ' + r.error) : (r?.state === 'RUNNING' ? 'a consultar' : 'ok');
      setSaldoInfo({
        estado,
        sim: simSlot,
        mb: mb != null ? String(mb) : undefined,
        mt: mt != null ? String(mt) : undefined,
        hora: new Date().toLocaleString('pt-PT'),
      });
    } catch (e: any) {
      setSaldoInfo({ estado: 'erro: ' + (e.message || String(e)), sim: simSlot, hora: new Date().toLocaleString('pt-PT') });
    } finally {
      setConsultando(false);
    }
  }

return (
    <View style={s.root}>
      <Header />
      <ScrollView contentContainerStyle={s.content} showsVerticalScrollIndicator={false}>
        <Text style={s.title}>Painel</Text>
        {expiraInfo ? (
          <View style={s.banner}>
            <Text style={s.bannerT}>⏱ {expiraInfo}</Text>
          </View>
        ) : null}

        <Text style={s.section}>RESUMO DO DIA</Text>
        <View style={s.stats}>
          <View style={s.stat}><Text style={s.statNum}>0</Text><Text style={s.statLbl}>Vendas hoje</Text></View>
          <View style={s.stat}><Text style={s.statNum}>0</Text><Text style={s.statLbl}>MB enviados</Text></View>
          <View style={s.stat}><Text style={s.statNum}>0 MT</Text><Text style={s.statLbl}>Lucro</Text></View>
        </View>

        <Text style={s.section}>SALDO SIM</Text>
        <View style={s.card}>
          <Text style={s.cardTitle}>Consultar saldo (USSD real)</Text>
          <View style={s.rowBtns}>
            <Pressable style={[s.btn, s.btnHalf]} onPress={() => consultarSaldo(1)} disabled={consultando}>
              <Text style={s.btnT}>{consultando ? '…' : 'SIM 1'}</Text>
            </Pressable>
            <Pressable style={[s.btn, s.btnHalf]} onPress={() => consultarSaldo(2)} disabled={consultando}>
              <Text style={s.btnT}>{consultando ? '…' : 'SIM 2'}</Text>
            </Pressable>
          </View>
          {saldoInfo ? (
            <View style={s.saldoBox}>
              <Text style={s.saldoT}>
                {saldoInfo.estado === 'ok'
                  ? `SIM ${saldoInfo.sim}: ${saldoInfo.mb || '—'} MB · ${saldoInfo.mt || '—'} MT`
                  : `SIM ${saldoInfo.sim}: ${saldoInfo.estado}`}
              </Text>
              {saldoInfo.hora ? <Text style={s.muted}>{saldoInfo.hora}</Text> : null}
            </View>
          ) : null}
        </View>

        <Text style={s.section}>ATALHOS</Text>
        <View style={s.rowBtns}>
          <Pressable style={[s.btn, s.btnHalf]} onPress={() => router.push('/(tabs)/operacoes')}>
            <Text style={s.btnT}>⇄ Operações</Text>
          </Pressable>
          <Pressable style={[s.btn, s.btnHalf]} onPress={() => router.push('/(tabs)/config')}>
            <Text style={s.btnT}>⚙ Config</Text>
          </Pressable>
        </View>
        <View style={s.rowBtns}>
          <Pressable style={[s.btn, s.btnHalf]} onPress={() => router.push('/(tabs)/precos')}>
            <Text style={s.btnT}>🏷 Preços</Text>
          </Pressable>
          <Pressable style={[s.btn, s.btnHalf]} onPress={() => router.push('/(tabs)/logs')}>
            <Text style={s.btnT}>≋ Logs</Text>
          </Pressable>
        </View>

        <Text style={s.section}>AUTO-ENVIO ANTES DE EXPIRAR</Text>
        <View style={s.card}>
          <Text style={s.sub}>Envia o restante de MB automaticamente X minutos antes da hora configurada (motor antigo).</Text>
          <Text style={s.label}>Hora limite (HH:MM)</Text>
          <TextInput style={s.input} value={expirationHour} onChangeText={setExpirationHour} placeholder="17:00" placeholderTextColor="#555" />
          <Text style={s.label}>Número destino</Text>
          <TextInput style={s.input} value={expirationDest} onChangeText={setExpirationDest} placeholder="84xxxxxxx" placeholderTextColor="#555" keyboardType="phone-pad" />
          <Pressable style={[s.btn, autoSend && s.btnOn]} onPress={async () => {
            const next = !autoSend;
            setAutoSend(next);
            try {
              if (Native?.setAutoSendConfig) await Native.setAutoSendConfig({ enabled: next, hour: expirationHour, destination: expirationDest });
              else if (Native?.setPreference) await Native.setPreference('auto_send', JSON.stringify({ enabled: next, hour: expirationHour, destination: expirationDest }));
              Alert.alert(next ? 'Auto-envio ativo' : 'Auto-envio desligado', next ? `Antes de ${expirationHour} → ${expirationDest || '—'}` : '');
            } catch (e: any) {
              Alert.alert('Erro', e?.message || String(e));
            }
          }}>
            <Text style={s.btnT}>{autoSend ? '● AUTO-ENVIO ATIVO' : '○ ATIVAR AUTO-ENVIO'}</Text>
          </Pressable>
        </View>

        <Text style={s.section}>DISPOSITIVO</Text>
        <View style={s.card}>
          <View style={s.row}><Text style={s.rowL}>Android ID</Text><Text style={s.rowV} numberOfLines={1}>{deviceId || '—'}</Text></View>
          <View style={s.div} />
          <View style={s.row}><Text style={s.rowL}>Serviço</Text><Text style={[s.rowV, status?.running ? s.good : s.warn]}>{status?.running ? 'Ativo' : 'Parado'}</Text></View>
        </View>

        <Text style={s.section}>NOVIDADES</Text>
        <View style={s.card}>
          <Pressable style={s.btn} onPress={() => setShowNovidades(!showNovidades)}>
            <Text style={s.btnT}>{showNovidades ? 'Ocultar' : 'Ver novidades'} ({novidades.length})</Text>
          </Pressable>
          {showNovidades && novidades.map((n) => (
            <View key={n.id} style={s.novItem}>
              <Text style={s.sub}>{n.message}</Text>
              {n.created_at ? <Text style={s.muted}>{n.created_at}</Text> : null}
            </View>
          ))}
          {showNovidades && !novidades.length ? <Text style={s.muted}>Sem novidades.</Text> : null}
        </View>
      </ScrollView>
    </View>
  );
}

const s = StyleSheet.create({
  root: { flex: 1, backgroundColor: '#000' },
  content: { paddingHorizontal: 16, paddingBottom: 40 },
  title: { color: '#fff', fontSize: 26, fontWeight: '800', marginBottom: 8 },
  section: { color: '#888', fontSize: 11, fontWeight: '800', letterSpacing: 1.2, marginTop: 18, marginBottom: 8 },
  banner: { backgroundColor: '#0d1f12', borderWidth: 1, borderColor: '#1b5e20', borderRadius: 12, padding: 12, marginBottom: 8 },
  bannerT: { color: '#81c784', fontSize: 13 },
  stats: { flexDirection: 'row', gap: 8 },
  stat: { flex: 1, backgroundColor: '#111', borderWidth: 1, borderColor: '#222', borderRadius: 14, padding: 12, alignItems: 'center' },
  statNum: { color: '#fff', fontSize: 16, fontWeight: '800' },
  statLbl: { color: '#888', fontSize: 11, marginTop: 4, textAlign: 'center' },
  card: { backgroundColor: '#111', borderWidth: 1, borderColor: '#222', borderRadius: 16, padding: 14, marginBottom: 4 },
  cardTitle: { color: '#fff', fontSize: 15, fontWeight: '700', marginBottom: 10 },
  sub: { color: '#999', fontSize: 13, lineHeight: 19, marginBottom: 8 },
  muted: { color: '#666', fontSize: 12, marginTop: 4 },
  label: { color: '#999', fontSize: 12, fontWeight: '600', marginTop: 8, marginBottom: 5 },
  input: { backgroundColor: '#0d0d0d', borderWidth: 1, borderColor: '#2a2a2a', borderRadius: 10, padding: 12, color: '#fff', fontSize: 14 },
  rowBtns: { flexDirection: 'row', gap: 8, marginBottom: 8 },
  btn: { backgroundColor: '#1f1f1f', borderWidth: 1, borderColor: '#333', borderRadius: 12, padding: 13, alignItems: 'center' },
  btnHalf: { flex: 1 },
  btnOn: { borderColor: '#e53935', backgroundColor: '#1a1010' },
  btnT: { color: '#fff', fontWeight: '700', fontSize: 13 },
  saldoBox: { marginTop: 10, padding: 10, backgroundColor: '#0a0a0a', borderRadius: 10 },
  saldoT: { color: '#4caf50', fontSize: 14, fontWeight: '600' },
  row: { flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 10 },
  rowL: { color: '#ccc', fontSize: 14 },
  rowV: { color: '#888', fontSize: 13, maxWidth: '55%', textAlign: 'right' },
  good: { color: '#4caf50' },
  warn: { color: '#ff9800' },
  div: { height: 1, backgroundColor: '#222' },
  novItem: { marginTop: 10, paddingTop: 10, borderTopWidth: 1, borderTopColor: '#222' },
});
