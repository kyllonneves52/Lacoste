import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, Pressable, TextInput } from 'react-native';
import { copyText } from '../../src/clipboard';
import * as Application from 'expo-application';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { requireNativeModule } from 'expo-modules-core';
import { useRouter } from 'expo-router';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';
import { API_BASE_URL } from '../../src/api';

const Native: any = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

export default function Associar() {
  const router = useRouter();
  const [androidId, setAndroidId] = useState('');
  const [token, setToken] = useState('');
  const [groupId, setGroupId] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState(false);
  const fb = (t: string, e = false) => { setMsg(t); setErr(e); };

  useEffect(() => {
    (async () => {
      let id = String(Application.androidId || '');
      try { if (Native?.getAndroidId) id = String(await Native.getAndroidId() || id); } catch {}
      setAndroidId(id);
    })();
  }, []);

  return (
    <View style={L.root}>
      <Header subtitle="Associar dispositivo" />
      <ScrollView contentContainerStyle={L.scroll} keyboardShouldPersistTaps="handled">
        <MoreMenu />
        <Text style={L.h1}>Associar dispositivo</Text>
        <View style={L.card}>
          <Text style={L.label}>Android ID</Text>
          <Text style={{ color: '#fff', marginBottom: 8 }} selectable>{androidId || '…'}</Text>
          <Pressable style={L.btn} onPress={async () => { try { await copyText(androidId); fb('Copiado'); } catch (e: any) { fb(e?.message || 'Falha ao copiar.', true); } }}><Text style={L.btnT}>COPIAR ID</Text></Pressable>
          <Text style={[L.label, { marginTop: 12 }]}>Token</Text>
          <TextInput style={L.input} value={token} onChangeText={setToken} autoCapitalize="none" placeholderTextColor="#555" />
          <Text style={L.label}>ID do grupo</Text>
          <TextInput style={L.input} value={groupId} onChangeText={setGroupId} autoCapitalize="none" placeholderTextColor="#555" />
          <Pressable style={L.btnPrimary} onPress={() => fb('No bot: .sacar VALOR ' + androidId + ' ' + (groupId || 'ID_GRUPO'))}><Text style={L.btnPrimaryT}>PREPARAR ASSOCIAÇÃO NO BOT</Text></Pressable>
          <Pressable style={[L.btnRed, { marginTop: 8 }]} onPress={async () => {
            fb('A ativar…');
            try {
              const r = await fetch(API_BASE_URL + '/v1/device/activate', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ androidId, device_id: androidId, token: token.trim(), group_id: groupId.trim(), groupId: groupId.trim() }),
              });
              const d = await r.json().catch(() => ({}));
              if (!r.ok || d.ok === false) throw new Error(d.message || 'Recusado');
              await AsyncStorage.multiSet([
                ['session_active', '1'],
                ['device_token', token.trim()],
                ['device_id', androidId],
                ['group_id', groupId.trim()],
                ['license_expires_at', String(d.expiresAt || d.license_expires_at || '')],
              ]);
              fb('Dispositivo ativado');
              router.replace('/(tabs)');
            } catch (e: any) { fb(e?.message || String(e), true); }
          }}><Text style={L.btnT}>ATIVAR DISPOSITIVO</Text></Pressable>
        </View>
        {msg ? <Text style={err ? L.statusErr : L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
