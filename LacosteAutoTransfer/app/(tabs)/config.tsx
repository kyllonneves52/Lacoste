import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, Pressable, TextInput, ActivityIndicator } from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import * as Application from 'expo-application';
import { requireNativeModule } from 'expo-modules-core';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';
import { humanValue } from '../../src/format';
import { api, API_BASE_URL } from '../../src/api';

const Native: any = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

export default function Config() {
  const [token, setToken] = useState('');
  const [deviceId, setDeviceId] = useState('');
  const [groupId, setGroupId] = useState('');
  const [fix1, setFix1] = useState('');
  const [fix2, setFix2] = useState('');
  const [creditPref, setCreditPref] = useState(1);
  const [smsMode, setSmsMode] = useState('todos');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState(false);
  const [busy, setBusy] = useState(false);
  const fb = (t: string, e = false) => { setMsg(t); setErr(e); };

  useEffect(() => {
    (async () => {
      let id = String(Application.androidId || '');
      try { if (Native?.getAndroidId) id = String(await Native.getAndroidId() || id); } catch {}
      setDeviceId(id);
      const v = await AsyncStorage.multiGet(['device_token', 'group_id', 'sms_mode', 'fixed_num_1', 'fixed_num_2']);
      if (v[0][1]) setToken(v[0][1]);
      if (v[1][1]) setGroupId(v[1][1]);
      if (v[2][1]) setSmsMode(v[2][1]);
      if (v[3][1]) setFix1(v[3][1]);
      if (v[4][1]) setFix2(v[4][1]);
      try { const nativeNums = await Native?.getFixedNumbers?.(); if (nativeNums?.sim1) setFix1(String(nativeNums.sim1)); if (nativeNums?.sim2) setFix2(String(nativeNums.sim2)); } catch {}
    })();
  }, []);

  async function guardarLigacao() {
    setBusy(true); fb('A guardar ligação…');
    try {
      await AsyncStorage.multiSet([
        ['device_token', token.trim()],
        ['group_id', groupId.trim()],
        ['device_id', deviceId],
        ['sms_mode', smsMode],
      ]);
      if (Native?.configureRemote && deviceId && token.trim()) {
        await Native.configureRemote(JSON.stringify({
          baseUrl: API_BASE_URL, deviceId, deviceToken: token.trim(), enabled: true, name: 'LACOSTE AUTO',
        }));
      }
      try { if (Native?.configureSms) await Native.configureSms(JSON.stringify({ mode: smsMode, enabled: smsMode !== 'off' })); } catch {}
      fb('Ligação guardada.');
    } catch (e: any) { fb(e?.message || String(e), true); }
    finally { setBusy(false); }
  }

  return (
    <View style={L.root}>
      <Header subtitle="Configurações" />
      <ScrollView contentContainerStyle={L.scroll} keyboardShouldPersistTaps="handled">
        <MoreMenu />
        <Text style={L.h1}>Configurações</Text>

        <Text style={L.section}>Ligação e limites</Text>
        <View style={L.card}>
          <View style={L.kv}><Text style={L.kvL}>Android ID</Text><Text style={L.kvV} selectable>{deviceId || '—'}</Text></View>
          <Text style={L.label}>Token</Text>
          <TextInput style={[L.input, { minHeight: 64 }]} value={token} onChangeText={setToken} multiline autoCapitalize="none" placeholderTextColor="#555" placeholder="Token .sacar" />
          <Text style={L.label}>ID do grupo</Text>
          <TextInput style={L.input} value={groupId} onChangeText={setGroupId} autoCapitalize="none" placeholderTextColor="#555" placeholder="120363…@g.us" />
          <Text style={L.label}>API</Text>
          <Text style={L.kvL}>{API_BASE_URL}</Text>
          <Pressable style={L.btnPrimary} onPress={guardarLigacao} disabled={busy}>
            {busy ? <ActivityIndicator color="#fff" /> : <Text style={L.btnPrimaryT}>GUARDAR LIGAÇÃO</Text>}
          </Pressable>
          <View style={[L.row, { marginTop: 8 }]}>
            <Pressable style={L.btn} onPress={async () => { try { await Native?.resetDailyLimit?.(1); fb('Reset SIM 1'); } catch (e: any) { fb(e?.message || String(e), true); } }}><Text style={L.btnT}>RESET SIM 1</Text></Pressable>
            <Pressable style={L.btn} onPress={async () => { try { await Native?.resetDailyLimit?.(2); fb('Reset SIM 2'); } catch (e: any) { fb(e?.message || String(e), true); } }}><Text style={L.btnT}>RESET SIM 2</Text></Pressable>
          </View>
          <Pressable style={[L.btnRed, { marginTop: 8 }]} onPress={async () => { try { await Native?.resetAllDailyLimits?.(); fb('Limites resetados'); } catch (e: any) { fb(e?.message || String(e), true); } }}><Text style={L.btnT}>RESETAR AMBOS</Text></Pressable>
        </View>

        <Text style={L.section}>Números fixos</Text>
        <View style={L.card}>
          <Text style={L.label}>Número fixo SIM 1</Text>
          <TextInput style={L.input} value={fix1} onChangeText={setFix1} keyboardType="phone-pad" placeholderTextColor="#555" />
          <Text style={L.label}>Número fixo SIM 2</Text>
          <TextInput style={L.input} value={fix2} onChangeText={setFix2} keyboardType="phone-pad" placeholderTextColor="#555" />
          <Pressable style={L.btnPrimary} onPress={async () => {
            try {
              await Native?.setFixedNumber?.(1, fix1.trim());
              await Native?.setFixedNumber?.(2, fix2.trim());
              await AsyncStorage.multiSet([['fixed_num_1', fix1.trim()], ['fixed_num_2', fix2.trim()]]);
              fb('Números fixos guardados');
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnPrimaryT}>GUARDAR NÚMEROS FIXOS</Text></Pressable>
        </View>

        <Text style={L.section}>Preferência de crédito</Text>
        <View style={L.card}>
          <View style={L.row}>
            <Pressable style={[L.chip, creditPref === 1 && L.chipOn]} onPress={() => setCreditPref(1)}><Text style={[L.chipT, creditPref === 1 && L.chipTOn]}>SIM 1</Text></Pressable>
            <Pressable style={[L.chip, creditPref === 2 && L.chipOn]} onPress={() => setCreditPref(2)}><Text style={[L.chipT, creditPref === 2 && L.chipTOn]}>SIM 2</Text></Pressable>
          </View>
          <Pressable style={[L.btnPrimary, { marginTop: 8 }]} onPress={async () => {
            try { await Native?.setCreditSimPreference?.(creditPref); fb('Preferência guardada'); }
            catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnPrimaryT}>GUARDAR PREFERÊNCIA</Text></Pressable>
        </View>

        <Text style={L.section}>SMS (.config sms)</Text>
        <View style={L.card}>
          <View style={[L.row, { flexWrap: 'wrap' }]}>
            {['off', 'voda', 'mov', 'todos'].map((m) => (
              <Pressable key={m} style={[L.chip, smsMode === m && L.chipOn]} onPress={() => setSmsMode(m)}>
                <Text style={[L.chipT, smsMode === m && L.chipTOn]}>{m.toUpperCase()}</Text>
              </Pressable>
            ))}
          </View>
          <Pressable style={[L.btnPrimary, { marginTop: 8 }]} onPress={async () => {
            try {
              await AsyncStorage.setItem('sms_mode', smsMode);
              if (Native?.configureSms) await Native.configureSms(JSON.stringify({ mode: smsMode, enabled: smsMode !== 'off' }));
              fb('Automação SMS guardada');
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnPrimaryT}>GUARDAR AUTOMAÇÃO SMS</Text></Pressable>
        </View>

        <Text style={L.section}>Monitor e FCM</Text>
        <View style={L.card}>
          <Pressable style={L.btnPrimary} onPress={async () => { try { await Native?.startBackgroundMonitor?.(); fb('Monitor iniciado'); } catch (e: any) { fb(e?.message || String(e), true); } }}><Text style={L.btnPrimaryT}>INICIAR MONITOR</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => { try { await Native?.stopBackgroundMonitor?.(); fb('Monitor parado'); } catch (e: any) { fb(e?.message || String(e), true); } }}><Text style={L.btnT}>PARAR MONITOR</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => { try { await Native?.syncFcm?.(); fb('FCM sincronizado'); } catch (e: any) { fb(e?.message || String(e), true); } }}><Text style={L.btnT}>SINCRONIZAR FCM</Text></Pressable>
          <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => { try { const h = await api.health(); fb('API: ' + humanValue(h)); } catch (e: any) { fb(e?.message || String(e), true); } }}><Text style={L.btnT}>TESTAR API</Text></Pressable>
        </View>
        {msg ? <Text style={err ? L.statusErr : L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
