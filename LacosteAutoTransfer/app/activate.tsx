import React, { useEffect, useState } from 'react';
import {
  View, Text, TextInput, Pressable, StyleSheet, Image, ActivityIndicator,
  ScrollView, KeyboardAvoidingView, Platform, Alert,
} from 'react-native';
import * as Clipboard from 'expo-clipboard';
import * as Application from 'expo-application';
import { router } from 'expo-router';
import { activateOnServer, getLocalSession, recoverSession, formatExpires, SessionInfo } from '../src/session';
import { API_BASE_URL } from '../src/api';
import { NativeModules } from 'react-native';

export default function ActivateScreen() {
  const [groupId, setGroupId] = useState('');
  const [token, setToken] = useState('');
  const [deviceId, setDeviceId] = useState('');
  const [loading, setLoading] = useState(false);
  const [checking, setChecking] = useState(true);
  const [error, setError] = useState('');
  const [session, setSession] = useState<SessionInfo | null>(null);

  useEffect(() => {
    (async () => {
      try {
        let androidId = '';
        try {
          androidId = (Application as any).getAndroidId?.() || Application.androidId || '';
        } catch {}
        if (!androidId) {
          try {
            const AsyncStorage = (await import('@react-native-async-storage/async-storage')).default;
            androidId = (await AsyncStorage.getItem('device_id')) || '';
          } catch {}
        }
        setDeviceId(androidId || '');
        const local = await getLocalSession();
        if (local.deviceId) setDeviceId(local.deviceId);
        if (local.groupId) setGroupId(local.groupId);
        if (local.token) setToken(local.token);
        if (local.activated && local.daysLeft > 0) {
          setSession(local);
          router.replace('/(tabs)');
          return;
        }
        // Tenta recuperar do servidor
        if (androidId) {
          const rec = await recoverSession(androidId, local.token || undefined);
          if (rec.activated) {
            setSession(rec);
            router.replace('/(tabs)');
            return;
          }
          if (rec.error && !local.token) setError('');
        }
      } finally {
        setChecking(false);
      }
    })();
  }, []);

  async function pasteToken() {
    try {
      const t = await Clipboard.getStringAsync();
      if (t?.trim()) setToken(t.trim());
      else Alert.alert('Área de transferência', 'Nada para colar.');
    } catch {
      Alert.alert('Erro', 'Não foi possível ler a área de transferência.');
    }
  }

  async function onSave() {
    setLoading(true);
    setError('');
    const res = await activateOnServer({
      groupId: groupId.trim(),
      token: token.trim(),
      deviceId: deviceId.trim(),
    });
    setLoading(false);
    if (!res.activated) {
      setError(res.error || 'Ativação recusada.');
      return;
    }
    setSession(res);
    // Liga o motor nativo + grava expiresAt para bloquear USSD se expirar
    try {
      const Native = NativeModules.MozUssd || NativeModules.MozUssdModule || NativeModules.mozussd;
      if (Native?.configureRemote) {
        await Native.configureRemote(JSON.stringify({
          enabled: true,
          baseUrl: API_BASE_URL,
          deviceId: res.deviceId,
          deviceToken: res.token,
          expiresAt: res.expiresAt || '',
          pullUrl: API_BASE_URL + '/devices/' + res.deviceId + '/pull',
          resultUrl: API_BASE_URL + '/devices/' + res.deviceId + '/result',
        }));
      }
    } catch {}
    router.replace('/(tabs)');
  }

  if (checking) {
    return (
      <View style={s.center}>
        <ActivityIndicator color="#e53935" size="large" />
        <Text style={s.muted}>A verificar sessão…</Text>
      </View>
    );
  }

  return (
    <KeyboardAvoidingView style={s.root} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
      <ScrollView contentContainerStyle={s.content} keyboardShouldPersistTaps="handled">
        <View style={s.logoWrap}>
          <Image source={require('../assets/icon.png')} style={s.logo} resizeMode="contain" />
          <Text style={s.brand}>LACOSTE AUTO</Text>
          <Text style={s.tag}>KN · Transferências automáticas</Text>
        </View>

        <View style={s.card}>
          <Text style={s.cardTitle}>Ativação do dispositivo</Text>
          <Text style={s.hint}>
            1. No grupo de aluguel: *.meuid*{'\n'}
            2. Depois: *.sacar* valor e o ID{'\n'}
            3. Cole aqui o token que o bot enviar
          </Text>

          <Text style={s.label}>ID do grupo</Text>
          <TextInput
            style={s.input}
            value={groupId}
            onChangeText={setGroupId}
            placeholder="120363…@g.us"
            placeholderTextColor="#555"
            autoCapitalize="none"
            autoCorrect={false}
          />

          <Text style={s.label}>Token / Licença</Text>
          <View style={s.row}>
            <TextInput
              style={[s.input, { flex: 1, marginBottom: 0 }]}
              value={token}
              onChangeText={setToken}
              placeholder="Cole o token aqui"
              placeholderTextColor="#555"
              autoCapitalize="none"
              autoCorrect={false}
            />
            <Pressable style={s.paste} onPress={pasteToken}>
              <Text style={s.pasteT}>Colar</Text>
            </Pressable>
          </View>

          <Text style={s.label}>Android ID</Text>
          <TextInput
            style={[s.input, s.readonly]}
            value={deviceId}
            editable={false}
            selectTextOnFocus
          />

          {session?.daysLeft ? (
            <View style={s.daysBox}>
              <Text style={s.daysNum}>{session.daysLeft}</Text>
              <Text style={s.daysLbl}>dias restantes</Text>
              <Text style={s.daysExp}>Expira: {formatExpires(session.expiresAt)}</Text>
            </View>
          ) : null}

          {error ? <Text style={s.error}>{error}</Text> : null}

          <Pressable style={[s.btn, loading && { opacity: 0.6 }]} onPress={onSave} disabled={loading}>
            {loading ? <ActivityIndicator color="#fff" /> : <Text style={s.btnT}>SALVAR E CONECTAR</Text>}
          </Pressable>
        </View>

        <Text style={s.footer}>
          Nunca partilhe o token. Suporte: 848395255
        </Text>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const s = StyleSheet.create({
  root: { flex: 1, backgroundColor: '#000' },
  center: { flex: 1, backgroundColor: '#000', alignItems: 'center', justifyContent: 'center', gap: 12 },
  muted: { color: '#888' },
  content: { padding: 20, paddingTop: 48, paddingBottom: 40 },
  logoWrap: { alignItems: 'center', marginBottom: 28 },
  logo: { width: 96, height: 96, borderRadius: 20, marginBottom: 12 },
  brand: { color: '#fff', fontSize: 26, fontWeight: '900', letterSpacing: 1 },
  tag: { color: '#e53935', fontSize: 13, marginTop: 4, fontWeight: '600' },
  card: {
    backgroundColor: '#111', borderRadius: 18, borderWidth: 1, borderColor: '#222',
    padding: 18, gap: 6,
  },
  cardTitle: { color: '#fff', fontSize: 18, fontWeight: '800', marginBottom: 6 },
  hint: { color: '#999', fontSize: 13, lineHeight: 20, marginBottom: 12 },
  label: { color: '#aaa', fontSize: 12, marginTop: 8, marginBottom: 4, fontWeight: '600' },
  input: {
    backgroundColor: '#0a0a0a', borderWidth: 1, borderColor: '#333', borderRadius: 12,
    color: '#fff', paddingHorizontal: 14, paddingVertical: 12, fontSize: 14, marginBottom: 4,
  },
  readonly: { color: '#888' },
  row: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  paste: {
    backgroundColor: '#1f1f1f', borderWidth: 1, borderColor: '#e53935',
    borderRadius: 12, paddingHorizontal: 14, paddingVertical: 12,
  },
  pasteT: { color: '#e53935', fontWeight: '700', fontSize: 13 },
  daysBox: {
    marginTop: 12, backgroundColor: '#153d15', borderRadius: 12, padding: 14, alignItems: 'center',
  },
  daysNum: { color: '#a5d6a7', fontSize: 32, fontWeight: '900' },
  daysLbl: { color: '#a5d6a7', fontSize: 13 },
  daysExp: { color: '#7cb87e', fontSize: 11, marginTop: 4 },
  error: { color: '#ef5350', fontSize: 13, marginTop: 10, lineHeight: 18 },
  btn: {
    marginTop: 16, backgroundColor: '#e53935', borderRadius: 14,
    paddingVertical: 15, alignItems: 'center',
  },
  btnT: { color: '#fff', fontWeight: '800', fontSize: 15, letterSpacing: 0.5 },
  footer: { color: '#555', fontSize: 12, textAlign: 'center', marginTop: 24 },
});
