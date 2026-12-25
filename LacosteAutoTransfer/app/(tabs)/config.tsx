import React, { useEffect, useState } from 'react';
import { View, Text, StyleSheet, ScrollView, Pressable, TextInput, Alert, Switch } from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { requireNativeModule } from 'expo-modules-core';
import * as Application from 'expo-application';
import { useRouter } from 'expo-router';
import { Header } from '../../src/ui';
import { api } from '../../src/api';

const Native = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

export default function Config() {
  const router = useRouter();
  const [apiUrl, setApiUrl] = useState('');
  const [deviceId, setDeviceId] = useState('');
  const [token, setToken] = useState('');
  const [ussdCode, setUssdCode] = useState('*162#');
  const [autoRemote, setAutoRemote] = useState(true);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    (async () => {
      const id = String(Application.androidId || '');
      setDeviceId(id);
      const vals = await AsyncStorage.multiGet(['api_url', 'device_token', 'device_id', 'ussd_code']);
      if (vals[0][1]) setApiUrl(vals[0][1]);
      if (vals[1][1]) setToken(vals[1][1]);
      if (vals[2][1]) setDeviceId(vals[2][1]);
      if (vals[3][1]) setUssdCode(vals[3][1]);
    })();
  }, []);

  async function save() {
    setBusy(true);
    try {
      await AsyncStorage.multiSet([
        ['api_url', apiUrl.trim().replace(/\/$/, '')],
        ['device_token', token.trim()],
        ['device_id', deviceId.trim()],
        ['ussd_code', ussdCode.trim()],
      ]);
      if (apiUrl.trim() && token.trim() && deviceId.trim()) {
        try { await api.saveDeviceConfig?.(deviceId.trim(), token.trim(), apiUrl.trim()); } catch {}
      }
      if (Native?.configureRemote && apiUrl.trim() && deviceId.trim() && token.trim()) {
        await Native.configureRemote(JSON.stringify({
          baseUrl: apiUrl.trim().replace(/\/$/, ''),
          deviceId: deviceId.trim(),
          deviceToken: token.trim(),
          enabled: autoRemote,
          name: 'LACOSTE AUTO',
        }));
        // Pedir token FCM real imediatamente após associar (não espera onNewToken)
        try {
          if (typeof Native.syncFcm === 'function') {
            await Native.syncFcm();
          }
        } catch (e) {
          console.log('syncFcm after associate', e);
        }
      }
      Alert.alert('Configuração', 'Guardada. A sincronizar FCM…');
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

  async function resetLocal() {
    Alert.alert('Repor predefinições', 'Apaga configuração local (API, token, preferências).', [
      { text: 'Cancelar', style: 'cancel' },
      {
        text: 'Repor', style: 'destructive', onPress: async () => {
          await AsyncStorage.multiRemove(['api_url', 'device_token', 'device_id', 'ussd_code']);
          setApiUrl(''); setToken(''); setUssdCode('*162#');
          Alert.alert('Feito', 'Configuração local apagada.');
        },
      },
    ]);
  }

  return (
    <View style={s.root}>
      <Header />
      <Text style={s.title}>Configurações</Text>
      <ScrollView contentContainerStyle={s.content} showsVerticalScrollIndicator={false}>
        <Text style={s.section}>API E DISPOSITIVO</Text>
        <View style={s.card}>
          <Text style={s.label}>URL base da API (HTTPS)</Text>
          <TextInput style={s.input} value={apiUrl} onChangeText={setApiUrl} autoCapitalize="none" placeholder="https://…" placeholderTextColor="#555" />
          <Text style={s.label}>ID do dispositivo</Text>
          <TextInput style={s.input} value={deviceId} onChangeText={setDeviceId} autoCapitalize="none" placeholderTextColor="#555" />
          <Text style={s.label}>Token do dispositivo</Text>
          <TextInput style={s.input} value={token} onChangeText={setToken} autoCapitalize="none" secureTextEntry placeholderTextColor="#555" />
          <Pressable style={[s.btn, s.primary]} onPress={save} disabled={busy}><Text style={s.btnT}>{busy ? 'A GUARDAR…' : 'GUARDAR CONFIGURAÇÃO'}</Text></Pressable>
          <Pressable style={s.btn} onPress={testConn}><Text style={s.btnT}>TESTAR LIGAÇÃO</Text></Pressable>
        </View>

        <Text style={s.section}>USSD</Text>
        <View style={s.card}>
          <Text style={s.label}>Código USSD padrão</Text>
          <TextInput style={s.input} value={ussdCode} onChangeText={setUssdCode} autoCapitalize="none" placeholderTextColor="#555" />
          <View style={s.switchRow}>
            <Text style={s.rowL}>Automação remota</Text>
            <Switch value={autoRemote} onValueChange={setAutoRemote} trackColor={{ true: '#e53935' }} />
          </View>
          <Pressable style={s.btn} onPress={() => router.push('/(tabs)/operacoes')}><Text style={s.btnT}>IR PARA OPERAÇÕES</Text></Pressable>
          <Pressable style={s.btn} onPress={() => router.push('/automation')}><Text style={s.btnT}>AUTOMAÇÃO AVANÇADA</Text></Pressable>
        </View>

        <Text style={s.section}>SMS</Text>
        <View style={s.card}>
          <Pressable style={s.btn} onPress={() => router.push('/sms')}><Text style={s.btnT}>ABRIR SMS NATIVO</Text></Pressable>
        </View>

        <Text style={s.section}>AVANÇADO</Text>
        <View style={s.card}>
          <Pressable style={s.btn} onPress={async () => {
            try {
              const d = Native?.getDiagnostics ? await Native.getDiagnostics() : null;
              Alert.alert('Diagnóstico', d ? JSON.stringify(d, null, 2).slice(0, 800) : 'Sem dados');
            } catch (e: any) { Alert.alert('Erro', e.message); }
          }}><Text style={s.btnT}>VER DIAGNÓSTICO</Text></Pressable>
          <Pressable style={s.btn} onPress={resetLocal}><Text style={[s.btnT, { color: '#ff8a80' }]}>REPOR PREDEFINIÇÕES</Text></Pressable>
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
  rowL: { color: '#ccc', fontSize: 14 },
});
