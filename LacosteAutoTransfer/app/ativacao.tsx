import React, { useEffect, useState } from 'react';
import {
  View, Text, StyleSheet, TextInput, Pressable, Alert, Image,
  ScrollView, ActivityIndicator, KeyboardAvoidingView, Platform
} from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import * as Application from 'expo-application';
import * as Clipboard from 'expo-clipboard';
import { requireNativeModule } from 'expo-modules-core';
import { useRouter } from 'expo-router';
import { api, API_BASE_URL } from '../src/api';

const Native = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

export default function Ativacao() {
  const router = useRouter();
  const [groupId, setGroupId] = useState('');
  const [token, setToken] = useState('');
  const [androidId, setAndroidId] = useState('');
  const [busy, setBusy] = useState(false);
  const [erro, setErro] = useState('');
  const [expiresAt, setExpiresAt] = useState<string | null>(null);
  const [diasRestantes, setDiasRestantes] = useState<string | null>(null);

  useEffect(() => {
    (async () => {
      const id = String(Application.androidId || '').trim();
      setAndroidId(id);
      try {
        const vals = await AsyncStorage.multiGet(['device_token', 'group_id', 'license_expires_at']);
        if (vals[0][1]) setToken(vals[0][1]);
        if (vals[1][1]) setGroupId(vals[1][1]);
        if (vals[2][1]) {
          setExpiresAt(vals[2][1]);
          calcDias(vals[2][1]);
        }
        // Só entra se token + expiração futura existirem (nunca sem validar expira)
        const tok = vals[0][1];
        const exp = vals[2][1];
        if (tok && exp && new Date(exp) > new Date()) {
          // validação rápida API (máx 2s); se falhar rede mas exp local ok, entra
          try {
            const controller = new AbortController();
            const timer = setTimeout(() => controller.abort(), 2000);
            const r = await fetch(`${API_BASE_URL}/v1/device/activate`, {
              method: 'POST',
              headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify({ androidId: id, device_id: id, token: tok }),
              signal: controller.signal,
            });
            clearTimeout(timer);
            const d = await r.json().catch(() => ({} as any));
            if (r.ok && d.ok !== false && !(d.expiresAt && new Date(d.expiresAt) <= new Date())) {
              if (d.expiresAt) await AsyncStorage.setItem('license_expires_at', String(d.expiresAt));
              if (d.groupId) await AsyncStorage.setItem('group_id', String(d.groupId));
              await AsyncStorage.setItem('session_active', '1');
              router.replace('/');
            } else if (d.expiresAt && new Date(d.expiresAt) <= new Date()) {
              await AsyncStorage.setItem('session_active', '0');
              setErro(d.message || 'Aluguer expirado.');
            } else {
              // resposta inválida mas exp local ainda válida → entra (offline)
              await AsyncStorage.setItem('session_active', '1');
              router.replace('/');
            }
          } catch {
            // timeout/rede: exp local válida → entra
            await AsyncStorage.setItem('session_active', '1');
            router.replace('/');
          }
        } else {
          await AsyncStorage.setItem('session_active', '0');
        }
      } catch {}
    })();
  }, []);

  function calcDias(iso: string) {
    try {
      const exp = new Date(iso);
      const now = new Date();
      const ms = exp.getTime() - now.getTime();
      if (ms <= 0) { setDiasRestantes('Expirado'); return; }
      const d = Math.floor(ms / 86400000);
      const h = Math.floor((ms % 86400000) / 3600000);
      setDiasRestantes(d > 0 ? `${d} dia(s) e ${h}h` : `${h} hora(s)`);
    } catch { setDiasRestantes(null); }
  }

  async function colarToken() {
    try {
      const t = await Clipboard.getStringAsync();
      if (t && t.trim().length > 10) {
        setToken(t.trim());
        setErro('');
      } else {
        Alert.alert('Área de transferência', 'Não encontrei um token para colar.');
      }
    } catch {
      Alert.alert('Clipboard', 'Não foi possível ler a área de transferência.');
    }
  }

  async function salvarEConectar() {
    setErro('');
    const tok = token.trim();
    const gid = groupId.trim();
    if (!tok || tok.length < 16) {
      setErro('Cole o token completo recebido no grupo de aluguer.');
      return;
    }
    if (!androidId || androidId.length < 8) {
      setErro('Android ID não disponível neste aparelho.');
      return;
    }
    setBusy(true);
    try {
      // enroll em paralelo
      try { await api.enrollDevice?.(androidId); } catch {}

      const body: any = { androidId, device_id: androidId, token: tok };
      if (gid) body.groupId = gid;

      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), 2000);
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
        await AsyncStorage.multiSet([['session_active', '0']]);
        try { await AsyncStorage.removeItem('device_token'); } catch {}
        // Parar executor se existir
        try { if (Native?.stopBackgroundMonitor) await Native.stopBackgroundMonitor(); } catch {}
        setErro(d.message || `Activação recusada (HTTP ${r.status}).`);
        return;
      }

      const exp = d.expiresAt || d.license_expires_at || null;
      if (exp && new Date(exp) <= new Date()) {
        setErro('Token/aluguer expirado. Renova no grupo de aluguer (.sacar).');
        await AsyncStorage.setItem('session_active', '0');
        return;
      }

      await AsyncStorage.multiSet([
        ['device_id', androidId],
        ['device_token', tok],
        ['api_url', API_BASE_URL],
        ['session_active', '1'],
        ['group_id', String(d.groupId || gid || '')],
        ['license_expires_at', String(exp || '')],
      ]);

      if (exp) {
        setExpiresAt(String(exp));
        calcDias(String(exp));
      }

      // Configurar agente remoto
      try {
        if (Native?.configureRemote) {
          await Native.configureRemote(JSON.stringify({
            baseUrl: API_BASE_URL,
            deviceId: androidId,
            deviceToken: tok,
            enabled: true,
            name: 'LACOSTE AUTO',
          }));
        }
        if (Native?.startBackgroundMonitor) await Native.startBackgroundMonitor();
        if (Native?.syncFcm) await Native.syncFcm();
      } catch {}

      router.replace('/');
    } catch (e: any) {
      setErro(e.message || String(e));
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
          <Text style={s.sub}>Ativação do dispositivo</Text>
        </View>

        {diasRestantes && expiresAt && new Date(expiresAt) > new Date() ? (
          <View style={s.badgeOk}>
            <Text style={s.badgeOkT}>✓ Válido · {diasRestantes}</Text>
            <Text style={s.badgeOkS}>
              Expira: {new Date(expiresAt).toLocaleString('pt-PT', { day: '2-digit', month: 'long', year: 'numeric', hour: '2-digit', minute: '2-digit' })}
            </Text>
          </View>
        ) : null}

        <View style={s.card}>
          <Text style={s.label}>ID do grupo (opcional se o token já estiver ligado)</Text>
          <TextInput
            style={s.input}
            value={groupId}
            onChangeText={setGroupId}
            autoCapitalize="none"
            autoCorrect={false}
            placeholder="120363…@g.us"
            placeholderTextColor="#555"
          />
          <Text style={s.hint}>Obtém com .meuid no teu grupo WhatsApp.</Text>

          <Text style={s.label}>Token / Licença</Text>
          <TextInput
            style={[s.input, { minHeight: 80 }]}
            value={token}
            onChangeText={setToken}
            autoCapitalize="none"
            autoCorrect={false}
            multiline
            placeholder="Cola o token recebido no grupo de aluguer"
            placeholderTextColor="#555"
          />
          <Pressable style={s.btnGhost} onPress={colarToken}>
            <Text style={s.btnGhostT}>📋 COLAR TOKEN DA ÁREA DE TRANSFERÊNCIA</Text>
          </Pressable>

          <Text style={s.label}>Android ID deste aparelho</Text>
          <Text style={s.id} selectable>{androidId || '…'}</Text>
        </View>

        {erro ? (
          <View style={s.errBox}>
            <Text style={s.errT}>{erro}</Text>
          </View>
        ) : null}

        <Pressable style={[s.btnPrimary, busy && { opacity: 0.6 }]} onPress={salvarEConectar} disabled={busy}>
          {busy ? <ActivityIndicator color="#fff" /> : <Text style={s.btnPrimaryT}>SALVAR E CONECTAR</Text>}
        </Pressable>

        <View style={s.help}>
          <Text style={s.helpTitle}>Como obter o token</Text>
          <Text style={s.helpT}>
            1. No grupo de aluguer, paga e envia o comprovativo.{"\n"}
            2. O bot deposita o saldo em MT.{"\n"}
            3. No teu grupo, envia .meuid e copia o ID do grupo.{"\n"}
            4. Volta ao grupo de aluguer e envia .sacar VALOR ANDROID_ID ID_GRUPO{"\n"}
            5. Recebes o token — cola aqui e toca em SALVAR E CONECTAR.
          </Text>
          <Text style={[s.helpT, { marginTop: 10, color: '#ffab91' }]}>
            Nunca partilhes o token. Está ligado a este Android ID.
          </Text>
        </View>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const s = StyleSheet.create({
  root: { flex: 1, backgroundColor: '#000' },
  content: { padding: 20, paddingBottom: 40 },
  logoWrap: { alignItems: 'center', marginTop: 24, marginBottom: 20 },
  logo: { width: 88, height: 88, borderRadius: 18, marginBottom: 12 },
  name: { color: '#fff', fontSize: 22, fontWeight: '900' },
  sub: { color: '#888', fontSize: 13, marginTop: 4 },
  badgeOk: { backgroundColor: '#153d15', borderRadius: 12, padding: 14, marginBottom: 14 },
  badgeOkT: { color: '#a5d6a7', fontWeight: '800', fontSize: 14 },
  badgeOkS: { color: '#81c784', fontSize: 12, marginTop: 4 },
  card: { backgroundColor: '#111', borderWidth: 1, borderColor: '#222', borderRadius: 16, padding: 16, marginBottom: 14 },
  label: { color: '#999', fontSize: 12, fontWeight: '600', marginBottom: 6, marginTop: 10 },
  input: { backgroundColor: '#0d0d0d', borderWidth: 1, borderColor: '#2a2a2a', borderRadius: 10, padding: 12, color: '#fff', fontSize: 14 },
  hint: { color: '#666', fontSize: 11, marginTop: 4 },
  id: { color: '#ccc', fontSize: 12, fontFamily: Platform.OS === 'ios' ? 'Menlo' : 'monospace' },
  btnGhost: { marginTop: 10, borderWidth: 1, borderColor: '#333', borderRadius: 10, padding: 12, alignItems: 'center' },
  btnGhostT: { color: '#aaa', fontWeight: '700', fontSize: 12 },
  btnPrimary: { backgroundColor: '#e53935', borderRadius: 14, padding: 16, alignItems: 'center', marginBottom: 16 },
  btnPrimaryT: { color: '#fff', fontWeight: '900', fontSize: 15, letterSpacing: 0.5 },
  errBox: { backgroundColor: '#3d1515', borderRadius: 12, padding: 14, marginBottom: 12 },
  errT: { color: '#ef9a9a', fontSize: 13, lineHeight: 20 },
  help: { backgroundColor: '#0d0d0d', borderRadius: 14, padding: 16, borderWidth: 1, borderColor: '#1a1a1a' },
  helpTitle: { color: '#fff', fontWeight: '800', fontSize: 14, marginBottom: 8 },
  helpT: { color: '#999', fontSize: 13, lineHeight: 20 },
});
