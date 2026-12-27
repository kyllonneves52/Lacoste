import React, { useEffect, useState } from 'react';
import {
  View, Text, StyleSheet, TextInput, Pressable, Image,
  ScrollView, ActivityIndicator, KeyboardAvoidingView, Platform, ToastAndroid,
} from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import * as Application from 'expo-application';
import * as Clipboard from 'expo-clipboard';
import { requireNativeModule } from 'expo-modules-core';
import { useRouter } from 'expo-router';
import { api, API_BASE_URL } from '../src/api';

const Native: any = (() => {
  try { return requireNativeModule('MozUssd'); } catch { return null; }
})();

async function resolveAndroidId(): Promise<string> {
  // 8 tentativas — nativo → Expo → storage
  for (let i = 0; i < 8; i++) {
    try {
      if (Native?.getAndroidId) {
        const v = String(await Native.getAndroidId() || '').trim();
        if (v.length >= 8) return v;
      }
    } catch {}
    try {
      const v = String(Application.androidId || '').trim();
      if (v.length >= 8) return v;
    } catch {}
    await new Promise((r) => setTimeout(r, 400 + i * 150));
  }
  try {
    const key = 'stable_android_id';
    let s = String((await AsyncStorage.getItem(key)) || '').trim();
    if (s.length >= 8) return s;
    s = ('loc' + Date.now().toString(36) + Math.random().toString(36).slice(2)).slice(0, 16);
    await AsyncStorage.setItem(key, s);
    return s;
  } catch {
    return '';
  }
}

export default function Ativacao() {
  const router = useRouter();
  const [groupId, setGroupId] = useState('');
  const [token, setToken] = useState('');
  const [androidId, setAndroidId] = useState('');
  const [busy, setBusy] = useState(false);
  const [erro, setErro] = useState('');
  const [okMsg, setOkMsg] = useState('');
  const [diasRestantes, setDiasRestantes] = useState<string | null>(null);

  useEffect(() => {
    let alive = true;
    (async () => {
      const id = await resolveAndroidId();
      if (alive) setAndroidId(id);

      try {
        const vals = await AsyncStorage.multiGet(['device_token', 'group_id', 'license_expires_at']);
        if (vals[0][1]) setToken(vals[0][1]);
        if (vals[1][1]) setGroupId(vals[1][1]);
        if (vals[2][1]) {
          const exp = vals[2][1]!;
          const tok = vals[0][1];
          if (tok && new Date(exp) > new Date()) {
            // sessão ainda válida → tabs
            await AsyncStorage.setItem('session_active', '1');
            router.replace('/(tabs)');
            return;
          }
          calcDias(exp);
        }
      } catch {}
    })();
    return () => { alive = false; };
  }, [router]);

  function calcDias(iso: string) {
    try {
      const exp = new Date(iso);
      const ms = exp.getTime() - Date.now();
      if (ms <= 0) { setDiasRestantes('Expirado'); return; }
      const d = Math.floor(ms / 86400000);
      const h = Math.floor((ms % 86400000) / 3600000);
      setDiasRestantes(d > 0 ? `${d} dia(s) e ${h}h` : `${h} hora(s)`);
    } catch {
      setDiasRestantes(null);
    }
  }

  async function copiarAndroidId() {
    setErro('');
    setOkMsg('');
    let id = androidId;
    if (!id || id.length < 8) {
      id = await resolveAndroidId();
      setAndroidId(id);
    }
    if (!id || id.length < 8) {
      setErro('Android ID ainda não disponível. Espera 1–2s e tenta de novo.');
      return;
    }
    try {
      await Clipboard.setStringAsync(String(id));
      setOkMsg('Android ID copiado.');
      if (Platform.OS === 'android') ToastAndroid.show('Copiado', ToastAndroid.SHORT);
    } catch (e: any) {
      setErro(e?.message || 'Falha ao copiar. Podes selecionar o ID e copiar manualmente.');
    }
  }

  async function colarToken() {
    try {
      const t = await Clipboard.getStringAsync();
      if (t && t.trim().length > 10) {
        setToken(t.trim());
        setErro('');
        setOkMsg('Token colado.');
      } else {
        setErro('Não encontrei um token na área de transferência.');
      }
    } catch {
      setErro('Não foi possível ler a área de transferência.');
    }
  }

  async function salvarEConectar() {
    setErro('');
    setOkMsg('');
    const tok = token.trim();
    const gid = groupId.trim();
    if (!tok || tok.length < 8) {
      setErro('Cola o token completo do .sacar (mín. 8 caracteres).');
      return;
    }
    let id = androidId;
    if (!id || id.length < 8) {
      id = await resolveAndroidId();
      setAndroidId(id);
    }
    if (!id || id.length < 8) {
      setErro('Android ID indisponível. Espera o ID aparecer e tenta de novo.');
      return;
    }

    setBusy(true);
    setOkMsg('A validar token na API…');
    try {
      try { await api.enrollDevice?.(id); } catch {}

      const body: any = {
        androidId: id,
        device_id: id,
        token: tok,
        group_id: gid || undefined,
        groupId: gid || undefined,
      };

      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), 12000);
      let r: Response;
      try {
        r = await fetch(`${API_BASE_URL}/v1/device/activate`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(body),
          signal: controller.signal,
        });
      } finally {
        clearTimeout(timer);
      }

      const d = await r.json().catch(() => ({} as any));
      if (!r.ok || d.ok === false) {
        await AsyncStorage.setItem('session_active', '0');
        try { await AsyncStorage.removeItem('device_token'); } catch {}
        try { if (Native?.stopBackgroundMonitor) await Native.stopBackgroundMonitor(); } catch {}
        setOkMsg('');
        setErro(d.message || d.error || `Activação recusada (HTTP ${r.status}).`);
        return;
      }

      const exp = d.expiresAt || d.license_expires_at || null;
      if (exp && new Date(exp) <= new Date()) {
        setOkMsg('');
        setErro('Token/aluguer expirado. Renova no grupo (.sacar).');
        await AsyncStorage.setItem('session_active', '0');
        return;
      }

      await AsyncStorage.multiSet([
        ['session_active', '1'],
        ['device_token', tok],
        ['device_id', id],
        ['group_id', gid || ''],
        ['license_expires_at', String(exp || '')],
      ]);

      try {
        if (Native?.configureRemote) {
          await Native.configureRemote(JSON.stringify({
            baseUrl: API_BASE_URL,
            deviceId: id,
            deviceToken: tok,
            enabled: true,
            name: 'LACOSTE AUTO',
          }));
        }
        if (Native?.startBackgroundMonitor) await Native.startBackgroundMonitor();
        if (Native?.syncFcm) await Native.syncFcm();
      } catch {}

      setOkMsg('Ativado com sucesso. A abrir o painel…');
      if (Platform.OS === 'android') ToastAndroid.show('Ativado', ToastAndroid.SHORT);
      router.replace('/(tabs)');
    } catch (e: any) {
      setOkMsg('');
      if (e?.name === 'AbortError') {
        setErro('Tempo esgotado (12s) a contactar a API. Verifica a rede.');
      } else {
        setErro(e?.message || String(e));
      }
      await AsyncStorage.setItem('session_active', '0');
    } finally {
      setBusy(false);
    }
  }

  return (
    <KeyboardAvoidingView style={s.root} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
      <ScrollView contentContainerStyle={s.content} keyboardShouldPersistTaps="handled">
        <View style={s.logoWrap}>
          <Image
            source={require('../assets/icons/icon-192.png')}
            style={s.logo}
            resizeMode="contain"
          />
          <Text style={s.name}>LACOSTE AUTO</Text>
          <Text style={s.sub}>Ativa o dispositivo com o token e o ID do grupo</Text>
          {diasRestantes ? <Text style={s.days}>⏱ {diasRestantes}</Text> : null}
        </View>

        <View style={s.card}>
          <Text style={s.label}>Android ID deste aparelho</Text>
          <Text style={s.id} selectable>{androidId || 'A carregar…'}</Text>
          <Pressable style={s.btnGhost} onPress={copiarAndroidId}>
            <Text style={s.btnGhostT}>📋 COPIAR ANDROID ID</Text>
          </Pressable>

          <Text style={s.label}>ID do grupo</Text>
          <TextInput
            style={s.input}
            value={groupId}
            onChangeText={setGroupId}
            autoCapitalize="none"
            autoCorrect={false}
            placeholder="120363…@g.us"
            placeholderTextColor="#555"
          />

          <Text style={s.label}>Token do dispositivo</Text>
          <TextInput
            style={[s.input, { minHeight: 80 }]}
            value={token}
            onChangeText={setToken}
            autoCapitalize="none"
            autoCorrect={false}
            multiline
            placeholder="Cola o token do .sacar / aluguer"
            placeholderTextColor="#555"
          />
          <Pressable style={s.btnGhost} onPress={colarToken}>
            <Text style={s.btnGhostT}>📋 COLAR TOKEN</Text>
          </Pressable>
        </View>

        {erro ? (
          <View style={s.errBox}>
            <Text style={s.errT}>{erro}</Text>
          </View>
        ) : null}
        {okMsg && !erro ? (
          <View style={s.okBox}>
            <Text style={s.okT}>{okMsg}</Text>
          </View>
        ) : null}

        <Pressable
          style={[s.btnPrimary, busy && { opacity: 0.65 }]}
          onPress={salvarEConectar}
          disabled={busy}
        >
          {busy
            ? <ActivityIndicator color="#fff" />
            : <Text style={s.btnPrimaryT}>SALVAR E CONECTAR</Text>}
        </Pressable>

        <Text style={s.foot}>Validação na API · sem expiração futura não entra</Text>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const s = StyleSheet.create({
  root: { flex: 1, backgroundColor: '#000' },
  content: { padding: 20, paddingBottom: 48 },
  logoWrap: { alignItems: 'center', marginTop: 28, marginBottom: 20 },
  logo: { width: 88, height: 88, borderRadius: 22, marginBottom: 12 },
  name: { color: '#fff', fontSize: 22, fontWeight: '900' },
  sub: { color: '#888', fontSize: 13, marginTop: 6, textAlign: 'center' },
  days: { color: '#81c784', marginTop: 8, fontSize: 13 },
  card: {
    backgroundColor: '#111',
    borderRadius: 14,
    borderWidth: 1,
    borderColor: '#222',
    padding: 16,
    marginBottom: 14,
  },
  label: { color: '#aaa', fontSize: 12, fontWeight: '700', marginTop: 12, marginBottom: 6 },
  id: { color: '#fff', fontSize: 13, fontFamily: Platform.OS === 'android' ? 'monospace' : 'Courier', marginBottom: 8 },
  input: {
    backgroundColor: '#0a0a0a',
    borderWidth: 1,
    borderColor: '#333',
    borderRadius: 10,
    color: '#fff',
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 14,
  },
  btnGhost: {
    marginTop: 8,
    paddingVertical: 10,
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#333',
    alignItems: 'center',
  },
  btnGhostT: { color: '#e53935', fontWeight: '700', fontSize: 13 },
  btnPrimary: {
    backgroundColor: '#e53935',
    borderRadius: 12,
    paddingVertical: 16,
    alignItems: 'center',
    marginTop: 8,
  },
  btnPrimaryT: { color: '#fff', fontWeight: '900', fontSize: 15, letterSpacing: 0.5 },
  errBox: {
    backgroundColor: '#2a1010',
    borderRadius: 10,
    padding: 12,
    marginBottom: 10,
    borderWidth: 1,
    borderColor: '#5c1a1a',
  },
  errT: { color: '#ef9a9a', fontSize: 13, textAlign: 'center' },
  okBox: {
    backgroundColor: '#0d1f12',
    borderRadius: 10,
    padding: 12,
    marginBottom: 10,
    borderWidth: 1,
    borderColor: '#1b5e20',
  },
  okT: { color: '#a5d6a7', fontSize: 13, textAlign: 'center' },
  foot: { color: '#555', fontSize: 11, textAlign: 'center', marginTop: 16 },
});
