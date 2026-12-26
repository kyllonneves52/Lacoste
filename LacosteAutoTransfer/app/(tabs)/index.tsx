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

  async function consultarSaldo() {
    if (!Native?.consultBalance) {
      Alert.alert('Saldo', 'Função consultBalance não disponível neste build.');
      return;
    }
    setConsultando(true);
    setSaldoInfo({ estado: 'A consultar…', hora: new Date().toLocaleString('pt-PT') });
    try {
      // Tenta SIM 1; se o nativo suportar escolha, o utilizador pode repetir
      const r = await Native.consultBalance(1);
      const mb = r?.mb ?? r?.balanceMb ?? r?.saldoMb ?? r?.balance;
      const mt = r?.mt ?? r?.balanceMt ?? r?.saldoMt ?? r?.credit;
      const estado = r?.error ? ('erro: ' + r.error) : (r?.state === 'RUNNING' ? 'a consultar' : 'sucesso');
      setSaldoInfo({
        estado,
        sim: 1,
        mb: mb != null ? String(mb) : undefined,
        mt: mt != null ? String(mt) : undefined,
        hora: new Date().toLocaleString('pt-PT'),
      });
    } catch (e: any) {
      setSaldoInfo({ estado: 'erro: ' + (e.message || String(e)), hora: new Date().toLocaleString('pt-PT') });
    } finally {
      setConsultando(false);
    }
  }

  return (
    <View style={s.root}>
      <Header />
      <Text style={s.title}>Painel</Text>
      {expiraInfo ? (
        <Text style={{ color: '#81c784', paddingHorizontal: 16, marginBottom: 8, fontSize: 13 }}>
          ⏱ {expiraInfo}
        </Text>
      ) : null}
      <ScrollView contentContainerStyle={s.content} showsVerticalScrollIndicator={false}>
        <View style={s.stats}>
          <View style={s.stat}><Text style={s.statNum}>0</Text><Text style={s.statLbl}>Vendas hoje</Text></View>
          <View style={s.stat}><Text style={s.statNum}>0</Text><Text style={s.statLbl}>SMS enviados</Text></View>
          <View style={s.stat}><Text style={s.statNum}>—</Text><Text style={s.statLbl}>Saldo SIM</Text></View>
          <View style={s.stat}><Text style={[s.statNum, { color: '#4caf50' }]}>Online</Text><Text style={s.statLbl}>Estado</Text></View>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Saldo</Text>
          <Pressable style={s.btn} onPress={consultarSaldo} disabled={consultando}>
            <Text style={s.btnT}>{consultando ? 'A CONSULTAR…' : '📊 CONSULTAR SALDO'}</Text>
          </Pressable>
          {saldoInfo && (
            <View style={{ marginTop: 12, gap: 6 }}>
              <Text style={s.sub}>Estado: {saldoInfo.estado}</Text>
              {saldoInfo.sim != null && <Text style={s.sub}>SIM usado: SIM {saldoInfo.sim}</Text>}
              {saldoInfo.mb != null && <Text style={s.sub}>Saldo MB: {saldoInfo.mb} MB</Text>}
              {saldoInfo.mt != null && <Text style={s.sub}>Saldo MT: {saldoInfo.mt} MT</Text>}
              {saldoInfo.hora && <Text style={s.sub}>Hora: {saldoInfo.hora}</Text>}
            </View>
          )}
          <Text style={[s.sub, { marginTop: 8 }]}>Se tiver 2 SIMs, use Operações para escolher SIM 1 ou 2.</Text>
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

        <View style={s.card}>
          <Pressable onPress={() => setShowNovidades(!showNovidades)} style={{ flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' }}>
            <Text style={s.cardTitle}>🔔 Novidades {novidades.length ? `(${novidades.length})` : ''}</Text>
            <Text style={{ color: '#e53935' }}>{showNovidades ? '▲' : '▼'}</Text>
          </Pressable>
          {showNovidades && (
            novidades.length === 0
              ? <Text style={s.sub}>Sem novidades.</Text>
              : novidades.slice(0, 10).map((n) => (
                <View key={n.id} style={{ paddingVertical: 8, borderBottomWidth: 1, borderBottomColor: '#222' }}>
                  <Text style={{ color: '#fff', fontSize: 13 }}>{n.message}</Text>
                  <Text style={{ color: '#666', fontSize: 11, marginTop: 4 }}>{n.created_at ? new Date(n.created_at).toLocaleString('pt-PT') : n.id}</Text>
                </View>
              ))
          )}
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Expiração da internet (MB)</Text>
          <Text style={s.sub}>Hora em que os MB acabam. 20 min antes: avisos de saldo. 3 min antes: auto-envio (deixa 10 MB) se estiver ligado.</Text>
          <Text style={s.sub}>Hora (HH:MM)</Text>
          <TextInput
            style={{ backgroundColor: '#0d0d0d', borderWidth: 1, borderColor: '#2a2a2a', borderRadius: 10, padding: 12, color: '#fff', marginBottom: 8 }}
            value={expirationHour}
            onChangeText={setExpirationHour}
            placeholder="17:00"
            placeholderTextColor="#555"
          />
          <Text style={s.sub}>Número destino auto-envio</Text>
          <TextInput
            style={{ backgroundColor: '#0d0d0d', borderWidth: 1, borderColor: '#2a2a2a', borderRadius: 10, padding: 12, color: '#fff', marginBottom: 8 }}
            value={expirationDest}
            onChangeText={setExpirationDest}
            keyboardType="phone-pad"
            placeholder="84xxxxxxx"
            placeholderTextColor="#555"
          />
          <Pressable style={s.btn} onPress={() => setAutoSend(!autoSend)}>
            <Text style={s.btnT}>Auto-envio: {autoSend ? 'LIGADO' : 'DESLIGADO'}</Text>
          </Pressable>
          <Pressable style={s.btn} onPress={salvarExpiracao}>
            <Text style={s.btnT}>GUARDAR EXPIRAÇÃO</Text>
          </Pressable>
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
