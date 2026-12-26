import React, { useCallback, useEffect, useState } from 'react';
import { View, Text, StyleSheet, ScrollView, Pressable, TextInput, Alert, Switch, Linking } from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { requireNativeModule } from 'expo-modules-core';
import * as Application from 'expo-application';
import { useRouter } from 'expo-router';
import { Header } from '../../src/ui';
import { api, API_BASE_URL } from '../../src/api';

const Native = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

type StatusMap = {
  accessibility?: string;
  callPermission?: string;
  smsPermission?: string;
  remote?: string;
  fcm?: string;
  battery?: string;
  lastError?: string;
};

export default function Config() {
  const router = useRouter();
  const [apiUrl, setApiUrl] = useState(API_BASE_URL);
  const [deviceId, setDeviceId] = useState('');
  const [token, setToken] = useState('');
  const [ussdCode, setUssdCode] = useState('*162#');
  const [autoRemote, setAutoRemote] = useState(true);
  const [busy, setBusy] = useState(false);
  const [st, setSt] = useState<StatusMap>({});

  const refreshStatus = useCallback(async () => {
    const next: StatusMap = {};
    try {
      if (Native?.getServiceStatus) {
        const s = await Native.getServiceStatus();
        next.accessibility = (s?.accessibilityEnabled || s?.accessibilityConnected) ? 'Ligada' : 'Desligada';
        next.callPermission = s?.callPermission ? 'Concedida' : 'Pendente';
        next.smsPermission = s?.smsPermission ? 'Concedida' : (s?.canSendSms ? 'Concedida' : 'Pendente');
        next.remote = s?.remoteEnabled || s?.agentEnabled ? 'Ativa' : 'Inativa';
        next.fcm = s?.fcmReady || s?.pushConfigured ? 'OK' : 'Não configurado';
        next.battery = s?.batteryOptimized === false ? 'Ignorada (bom)' : 'Pode limitar';
      } else if (Native?.getStatus) {
        const s = await Native.getStatus();
        next.accessibility = s?.accessibility ? 'Ligada' : 'Desligada';
        next.remote = s?.remote ? 'Ativa' : 'Inativa';
      }
      if (Native?.getDiagnostics) {
        try {
          const d = await Native.getDiagnostics();
          if (d?.lastError) next.lastError = String(d.lastError).slice(0, 120);
        } catch {}
      }
    } catch (e: any) {
      next.lastError = e?.message || String(e);
    }
    setSt(next);
  }, []);

  useEffect(() => {
    (async () => {
      const id = String(Application.androidId || '');
      setDeviceId(id);
      const vals = await AsyncStorage.multiGet(['api_url', 'device_token', 'device_id', 'ussd_code', 'auto_remote']);
      setApiUrl(API_BASE_URL);
      if (vals[1][1]) setToken(vals[1][1]);
      if (vals[2][1]) setDeviceId(vals[2][1]);
      if (vals[3][1]) setUssdCode(vals[3][1]);
      if (vals[4][1] != null) setAutoRemote(vals[4][1] === '1' || vals[4][1] === 'true');
      await refreshStatus();
    })();
  }, [refreshStatus]);

  async function save() {
    setBusy(true);
    try {
      await AsyncStorage.multiSet([
        ['api_url', API_BASE_URL],
        ['device_token', token.trim()],
        ['device_id', deviceId.trim()],
        ['ussd_code', ussdCode.trim()],
        ['auto_remote', autoRemote ? '1' : '0'],
      ]);
      if (token.trim() && deviceId.trim()) {
        try { await api.saveDeviceConfig?.(deviceId.trim(), token.trim(), API_BASE_URL); } catch {}
      }
      if (Native?.configureRemote && deviceId.trim() && token.trim()) {
        await Native.configureRemote(JSON.stringify({
          baseUrl: API_BASE_URL,
          deviceId: deviceId.trim(),
          deviceToken: token.trim(),
          enabled: autoRemote,
          name: 'LACOSTE AUTO',
        }));
        try { if (typeof Native.syncFcm === 'function') await Native.syncFcm(); } catch {}
      }
      Alert.alert('Configuração', 'Guardada. A sincronizar FCM…');
      await refreshStatus();
    } catch (e: any) {
      Alert.alert('Erro', e.message || String(e));
    } finally {
      setBusy(false);
    }
  }

  async function testConn() {
    try {
      const h = await api.health();
      Alert.alert('Ligação', typeof h === 'object' ? JSON.stringify(h) : 'OK');
    } catch (e: any) {
      Alert.alert('Falha na ligação', e.message || String(e));
    }
  }

  function resetLocal() {
    Alert.alert('Repor predefinições', 'Apaga configuração local (API, token, preferências).', [
      { text: 'Cancelar', style: 'cancel' },
      {
        text: 'Repor', style: 'destructive', onPress: async () => {
          await AsyncStorage.multiRemove(['api_url', 'device_token', 'device_id', 'ussd_code', 'auto_remote', 'sms_token']);
          setToken('');
          setUssdCode('*162#');
          setAutoRemote(true);
          Alert.alert('Feito', 'Configuração local apagada.');
          await refreshStatus();
        },
      },
    ]);
  }

  async function openAcessibilidade() {
    try {
      if (Native?.openAccessibilitySettings) await Native.openAccessibilitySettings();
      else await Linking.sendIntent('android.settings.ACCESSIBILITY_SETTINGS');
      Alert.alert('Acessibilidade', 'Ative o serviço "Lacoste Auto" e volte à app.');
      setTimeout(refreshStatus, 1500);
    } catch (e: any) {
      try { await Linking.openSettings(); } catch {}
      Alert.alert('Acessibilidade', 'Abra Definições → Acessibilidade → ative "Lacoste Auto".');
    }
  }

  async function openPermissoes() {
    try {
      if (Native?.openAppSettings) await Native.openAppSettings();
      else await Linking.openSettings();
      Alert.alert('Permissões', 'Conceda Telefone / Chamadas / SMS se ainda estiverem pendentes.');
      setTimeout(refreshStatus, 1500);
    } catch (e: any) {
      Alert.alert('Erro', e.message || String(e));
    }
  }

  async function openBateria() {
    try {
      if (Native?.openBatterySettings) await Native.openBatterySettings();
      else if (Native?.requestIgnoreBatteryOptimizations) await Native.requestIgnoreBatteryOptimizations();
      else await Linking.openSettings();
      Alert.alert('Bateria', 'Desative otimização de bateria para este app (sem restrições).');
      setTimeout(refreshStatus, 1500);
    } catch {
      await Linking.openSettings();
    }
  }

  async function syncFcmNow() {
    try {
      if (Native?.syncFcm) {
        await Native.syncFcm();
        Alert.alert('FCM', 'Sincronização pedida.');
      } else Alert.alert('FCM', 'syncFcm não disponível neste build.');
      await refreshStatus();
    } catch (e: any) {
      Alert.alert('FCM', e.message || String(e));
    }
  }

  async function toggleRemote(v: boolean) {
    setAutoRemote(v);
    try {
      await AsyncStorage.setItem('auto_remote', v ? '1' : '0');
      if (Native?.configureRemote && deviceId && token) {
        await Native.configureRemote(JSON.stringify({
          baseUrl: API_BASE_URL,
          deviceId,
          deviceToken: token,
          enabled: v,
          name: 'LACOSTE AUTO',
        }));
      }
      await refreshStatus();
    } catch {}
  }

  const pill = (ok?: boolean) => ({ color: ok ? '#81c784' : '#ef9a9a' });

  return (
    <View style={s.root}>
      <Header />
      <Text style={s.title}>Config</Text>
      <ScrollView contentContainerStyle={s.content} showsVerticalScrollIndicator={false}>

        <Text style={s.section}>ESTADO REAL</Text>
        <View style={s.card}>
          <View style={s.row}><Text style={s.rowL}>Acessibilidade</Text><Text style={[s.rowV, pill(st.accessibility === 'Ligada')]}>{st.accessibility || '…'}</Text></View>
          <View style={s.div} />
          <View style={s.row}><Text style={s.rowL}>Chamadas / Telefone</Text><Text style={[s.rowV, pill(st.callPermission === 'Concedida')]}>{st.callPermission || '…'}</Text></View>
          <View style={s.div} />
          <View style={s.row}><Text style={s.rowL}>SMS</Text><Text style={[s.rowV, pill(st.smsPermission === 'Concedida')]}>{st.smsPermission || '…'}</Text></View>
          <View style={s.div} />
          <View style={s.row}><Text style={s.rowL}>Automação remota</Text><Text style={[s.rowV, pill(st.remote === 'Ativa')]}>{st.remote || '…'}</Text></View>
          <View style={s.div} />
          <View style={s.row}><Text style={s.rowL}>FCM / Push</Text><Text style={[s.rowV, pill(st.fcm === 'OK')]}>{st.fcm || '…'}</Text></View>
          <View style={s.div} />
          <View style={s.row}><Text style={s.rowL}>Bateria</Text><Text style={s.rowV}>{st.battery || '…'}</Text></View>
          {st.lastError ? (
            <>
              <View style={s.div} />
              <Text style={[s.rowV, { color: '#ffab91', marginTop: 8 }]}>Último erro: {st.lastError}</Text>
            </>
          ) : null}
          <Pressable style={s.btn} onPress={refreshStatus}><Text style={s.btnT}>ATUALIZAR ESTADO</Text></Pressable>
        </View>

        <Text style={s.section}>LIGAÇÃO / TOKEN</Text>
        <View style={s.card}>
          <Text style={s.label}>API</Text>
          <Text style={s.rowV} selectable>{apiUrl}</Text>
          <Text style={s.label}>Android ID</Text>
          <Text style={s.rowV} selectable>{deviceId || '…'}</Text>
          <Text style={s.label}>Token / Licença</Text>
          <TextInput
            style={s.input}
            value={token}
            onChangeText={setToken}
            autoCapitalize="none"
            autoCorrect={false}
            placeholder="Cole o token do bot"
            placeholderTextColor="#555"
            multiline
          />
          <Text style={s.label}>Código USSD padrão</Text>
          <TextInput style={s.input} value={ussdCode} onChangeText={setUssdCode} autoCapitalize="none" placeholderTextColor="#555" />
          <View style={s.switchRow}>
            <Text style={s.rowL}>Automação remota</Text>
            <Switch value={autoRemote} onValueChange={toggleRemote} trackColor={{ true: '#e53935' }} />
          </View>
          <Pressable style={[s.btn, s.primary]} onPress={save} disabled={busy}>
            <Text style={s.btnT}>{busy ? 'A GUARDAR…' : 'GUARDAR CONFIGURAÇÃO'}</Text>
          </Pressable>
          <Pressable style={s.btn} onPress={testConn}><Text style={s.btnT}>TESTAR LIGAÇÃO API</Text></Pressable>
        </View>

        <Text style={s.section}>PERMISSÕES E SERVIÇOS</Text>
        <View style={s.card}>
          <Pressable style={s.btn} onPress={openAcessibilidade}>
            <Text style={s.btnT}>ABRIR ACESSIBILIDADE (Lacoste Auto)</Text>
          </Pressable>
          <Pressable style={s.btn} onPress={openPermissoes}>
            <Text style={s.btnT}>ABRIR PERMISSÕES DO APP</Text>
          </Pressable>
          <Pressable style={s.btn} onPress={openBateria}>
            <Text style={s.btnT}>OTIMIZAÇÃO DE BATERIA</Text>
          </Pressable>
          <Pressable style={s.btn} onPress={syncFcmNow}>
            <Text style={s.btnT}>SINCRONIZAR FCM AGORA</Text>
          </Pressable>
        </View>

        <Text style={s.section}>SMS</Text>
        <View style={s.card}>
          <Pressable style={s.btn} onPress={() => router.push('/sms')}>
            <Text style={s.btnT}>CONFIGURAÇÃO SMS NATIVO</Text>
          </Pressable>
        </View>

        <Text style={s.section}>NAVEGAÇÃO</Text>
        <View style={s.card}>
          <Pressable style={s.btn} onPress={() => router.push('/(tabs)/operacoes')}>
            <Text style={s.btnT}>IR PARA OPERAÇÕES USSD</Text>
          </Pressable>
          <Pressable style={s.btn} onPress={() => router.push('/automation')}>
            <Text style={s.btnT}>AUTOMAÇÃO AVANÇADA</Text>
          </Pressable>
        </View>

        <Text style={s.section}>SMS / VERIFICAÇÃO (igual ao bot)</Text>
        <View style={s.card}>
          <Text style={s.sub}>Mesma lógica do .config sms no WhatsApp. Guarda localmente e sincroniza quando o grupo estiver associado.</Text>
          {(['voda', 'mov', 'todos', 'off'] as const).map((opt) => (
            <Pressable
              key={opt}
              style={s.btn}
              onPress={async () => {
                try {
                  await AsyncStorage.setItem('sms_provider', opt);
                  const map: Record<string, string> = { voda: 'vodacom', mov: 'emola', todos: 'all', off: 'off' };
                  Alert.alert(
                    'SMS',
                    opt === 'off'
                      ? 'Verificação SMS desligada neste aparelho (local). No grupo use .config sms off para desligar no bot.'
                      : `Preferência local: ${opt}. No grupo WhatsApp use .config sms ${opt} para aplicar ao grupo.`
                  );
                  await refreshStatus();
                } catch (e: any) {
                  Alert.alert('Erro', e.message || String(e));
                }
              }}
            >
              <Text style={s.btnT}>
                {opt === 'voda' ? 'VODACOM / M-PESA' : opt === 'mov' ? 'MOVITEL / e-MOLA' : opt === 'todos' ? 'TODOS' : 'DESLIGADO'}
              </Text>
            </Pressable>
          ))}
          <Pressable style={s.btn} onPress={() => router.push('/sms')}>
            <Text style={s.btnT}>ABRIR SMS NATIVO (FILA / TOKEN)</Text>
          </Pressable>
        </View>

        <Text style={s.section}>AVANÇADO</Text>
        <View style={s.card}>
          <Pressable style={s.btn} onPress={async () => {
            try {
              const d = Native?.getDiagnostics ? await Native.getDiagnostics() : null;
              Alert.alert('Diagnóstico', d ? JSON.stringify(d, null, 2).slice(0, 900) : 'Sem dados do módulo nativo');
            } catch (e: any) { Alert.alert('Erro', e.message); }
          }}><Text style={s.btnT}>VER DIAGNÓSTICO NATIVO</Text></Pressable>
          <Pressable style={s.btn} onPress={resetLocal}>
            <Text style={[s.btnT, { color: '#ff8a80' }]}>REPOR PREDEFINIÇÕES LOCAIS</Text>
          </Pressable>
        </View>
      </ScrollView>
    </View>
  );
}

const s = StyleSheet.create({
  root: { flex: 1, backgroundColor: '#000' },
  title: { color: '#fff', fontSize: 26, fontWeight: '800', paddingHorizontal: 16, paddingBottom: 8 },
  content: { paddingHorizontal: 16, paddingBottom: 30 },
  section: { color: '#888', fontSize: 11, fontWeight: '700', letterSpacing: 1, marginTop: 14, marginBottom: 8 },
  card: { backgroundColor: '#111', borderWidth: 1, borderColor: '#222', borderRadius: 16, padding: 16, marginBottom: 4 },
  label: { color: '#999', fontSize: 12, fontWeight: '600', marginBottom: 5, marginTop: 8 },
  input: { backgroundColor: '#0d0d0d', borderWidth: 1, borderColor: '#2a2a2a', borderRadius: 10, padding: 12, color: '#fff', fontSize: 14 },
  btn: { marginTop: 10, backgroundColor: '#1f1f1f', borderWidth: 1, borderColor: '#333', borderRadius: 12, padding: 13, alignItems: 'center' },
  primary: { backgroundColor: '#222', borderColor: '#444' },
  btnT: { color: '#fff', fontWeight: '700', fontSize: 13 },
  switchRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', paddingVertical: 12 },
  row: { flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 10 },
  rowL: { color: '#ccc', fontSize: 14 },
  rowV: { color: '#888', fontSize: 13, maxWidth: '55%', textAlign: 'right' },
  sub: { color: '#999', fontSize: 13, lineHeight: 19, marginBottom: 10 },
  div: { height: 1, backgroundColor: '#222' },
});
