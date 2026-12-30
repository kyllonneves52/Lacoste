import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, Pressable, TextInput, ActivityIndicator, Platform, PermissionsAndroid, Linking, ToastAndroid } from 'react-native';
import { useRouter } from 'expo-router';
import { requireNativeModule } from 'expo-modules-core';
import * as Application from 'expo-application';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';
import { API_BASE_URL, api } from '../../src/api';
import { humanValue } from '../../src/format';

const Native: any = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

export default function Painel() {
  const router = useRouter();
  const [deviceId, setDeviceId] = useState('');
  const [expiraInfo, setExpiraInfo] = useState('Sessão — a carregar…');
  const [vendas, setVendas] = useState('0');
  const [mbHoje, setMbHoje] = useState('0');
  const [lucro, setLucro] = useState('— MT');
  const [receita, setReceita] = useState('— MT');
  const [sim1, setSim1] = useState('—');
  const [sim2, setSim2] = useState('—');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState(false);
  const [busy, setBusy] = useState(false);
  const [hour, setHour] = useState('17:00');
  const [dest, setDest] = useState('');
  const [autoSend, setAutoSend] = useState(false);
  const [novidades, setNovidades] = useState<{ id: string; message: string }[]>([]);
  const [permAcc, setPermAcc] = useState(false);
  const [permPhone, setPermPhone] = useState(false);
  const [permSms, setPermSms] = useState(false);
  const [permBat, setPermBat] = useState(false);

  function fb(t: string, isErr = false) {
    setMsg(t); setErr(isErr);
    try {
      if (Platform.OS === 'android' && ToastAndroid) ToastAndroid.show(String(t || ''), ToastAndroid.SHORT);
    } catch {}
  }

  async function refreshPerms() {
    try {
      if (Native?.getPermissionStatus) {
        const st = await Native.getPermissionStatus();
        setPermAcc(!!(st?.accessibility));
        setPermPhone(!!(st?.phone || st?.callPermission));
        setPermSms(!!(st?.sms));
        setPermBat(!!(st?.batteryExempt));
        return;
      }
    } catch {}
    try {
      if (Platform.OS === 'android') {
        setPermPhone(await PermissionsAndroid.check(PermissionsAndroid.PERMISSIONS.CALL_PHONE));
        setPermSms(
          (await PermissionsAndroid.check(PermissionsAndroid.PERMISSIONS.RECEIVE_SMS)) &&
          (await PermissionsAndroid.check(PermissionsAndroid.PERMISSIONS.READ_SMS))
        );
      }
    } catch {}
  }

  async function ativarAcessibilidade() {
    try {
      if (Native?.openAccessibilitySettings) {
        await Native.openAccessibilitySettings();
        fb('Abre o serviço Lacoste / USSD nas Acessibilidades e activa-o');
      } else {
        await Linking.sendIntent?.('android.settings.ACCESSIBILITY_SETTINGS')?.catch?.(() => Linking.openSettings());
        fb('Abre Acessibilidades e activa o Lacoste Auto');
      }
      setTimeout(refreshPerms, 1500);
    } catch (e: any) {
      try { await Linking.openSettings(); } catch {}
      fb('Não abriu acessibilidade: ' + (e?.message || e), true);
    }
  }

  async function ativarUssd() {
    try {
      if (Platform.OS !== 'android') { fb('Só Android', true); return; }
      const r = await PermissionsAndroid.request(
        PermissionsAndroid.PERMISSIONS.CALL_PHONE,
        {
          title: 'Permissão USSD / Telefone',
          message: 'O Lacoste Auto precisa de fazer chamadas USSD (*148#, *150#…) para enviar MB e saldo.',
          buttonPositive: 'Permitir',
          buttonNegative: 'Negar',
        }
      );
      // READ_PHONE_STATE ajuda a listar SIMs
      try {
        await PermissionsAndroid.request(PermissionsAndroid.PERMISSIONS.READ_PHONE_STATE);
      } catch {}
      const ok = r === PermissionsAndroid.RESULTS.GRANTED;
      setPermPhone(ok);
      if (ok) fb('USSD / Telefone activado');
      else {
        // fallback: ecrã de permissões da app
        try { if (Native?.requestPhonePermission) await Native.requestPhonePermission(); } catch {}
        fb('Permissão de telefone negada — activa nas definições da app', true);
      }
      setTimeout(refreshPerms, 800);
    } catch (e: any) {
      fb('Erro USSD: ' + (e?.message || e), true);
    }
  }

  async function ativarSms() {
    try {
      if (Platform.OS !== 'android') { fb('Só Android', true); return; }
      const r = await PermissionsAndroid.requestMultiple([
        PermissionsAndroid.PERMISSIONS.RECEIVE_SMS,
        PermissionsAndroid.PERMISSIONS.READ_SMS,
      ]);
      const ok =
        r['android.permission.RECEIVE_SMS'] === PermissionsAndroid.RESULTS.GRANTED &&
        r['android.permission.READ_SMS'] === PermissionsAndroid.RESULTS.GRANTED;
      setPermSms(ok);
      if (ok) fb('Permissões SMS activadas');
      else {
        try { if (Native?.requestSmsPermissions) await Native.requestSmsPermissions(); } catch {}
        fb('SMS incompleto — activa RECEIVE_SMS e READ_SMS', true);
      }
      setTimeout(refreshPerms, 800);
    } catch (e: any) {
      fb('Erro SMS: ' + (e?.message || e), true);
    }
  }

  async function desativarRestricoesBateria() {
    try {
      if (Native?.openBatteryOptimizationSettings) {
        await Native.openBatteryOptimizationSettings();
        fb('Confirma “Permitir” / sem restrições de bateria para o Lacoste');
      } else if (Native?.requestBatteryUnrestricted) {
        await Native.requestBatteryUnrestricted();
        fb('Abre definições de bateria');
      } else {
        await Linking.openSettings();
        fb('Em Bateria, põe Lacoste sem restrições', true);
      }
      setTimeout(refreshPerms, 1500);
    } catch (e: any) {
      try { await Linking.openSettings(); } catch {}
      fb('Erro bateria: ' + (e?.message || e), true);
    }
  }

  function atualizarContagem(expira: string) {
    const dt = new Date(expira);
    const ms = dt.getTime() - Date.now();
    if (!Number.isFinite(dt.getTime()) || ms <= 0) { setExpiraInfo('Plano expirado — renova no bot'); return; }
    const total = Math.floor(ms / 1000);
    const d = Math.floor(total / 86400);
    const h = Math.floor((total % 86400) / 3600);
    const m = Math.floor((total % 3600) / 60);
    const sec = total % 60;
    setExpiraInfo(`${d}d ${String(h).padStart(2,'0')}h ${String(m).padStart(2,'0')}m ${String(sec).padStart(2,'0')}s · ${dt.toLocaleString('pt-PT')}`);
  }

  useEffect(() => {
    let countdown: ReturnType<typeof setInterval> | null = null;
    (async () => {
      let id = '';
      try { if (Native?.getAndroidId) id = String(await Native.getAndroidId() || ''); } catch {}
      if (!id) id = String(Application.androidId || '');
      setDeviceId(id);
      const token = await AsyncStorage.getItem('device_token');
      let exp = await AsyncStorage.getItem('license_expires_at');
      if (token && id) {
        try {
          const lic: any = await api.licenseStatus();
          const serverExp = lic?.license?.expires_at || lic?.license?.expiresAt || lic?.expiresAt || '';
          if (serverExp) { exp = String(serverExp); await AsyncStorage.setItem('license_expires_at', exp); }
        } catch {}
      }
      if (exp) atualizarContagem(exp); else setExpiraInfo(token ? 'Plano ativo — a sincronizar validade' : 'Sessão — não ativada');
      countdown = setInterval(() => { if (exp) atualizarContagem(exp); }, 1000);
      if (token && id) {
        const h = { Authorization: `Bearer ${token}`, 'x-android-id': id, Accept: 'application/json' };
        try {
          const r = await fetch(API_BASE_URL + '/v1/device/dashboard', { headers: h });
          const j = await r.json();
          setVendas(String(j.ordersToday ?? j.vendas ?? j.sales ?? j.salesToday ?? 0));
          setMbHoje(String(j.mb ?? j.mbToday ?? j.megas ?? 0));
          const lu = j.profit ?? j.lucro ?? '—';
          const re = j.revenue ?? j.receita ?? '—';
          setLucro(String(lu) + (String(lu).includes('MT') ? '' : ' MT'));
          setReceita(String(re) + (String(re).includes('MT') ? '' : ' MT'));
        } catch {}
        try {
          const r = await fetch(API_BASE_URL + '/v1/device/expiration-config', { headers: h });
          const j = await r.json();
          if (j?.hour) setHour(j.hour);
          if (j?.destination) setDest(j.destination);
          setAutoSend(!!j.autoSend);
        } catch {}
        try {
          const r = await fetch(API_BASE_URL + '/v1/device/novidades', { headers: h });
          const j = await r.json();
          if (Array.isArray(j?.items)) setNovidades(j.items);
        } catch {}
      }
    })();
    return () => { if (countdown) clearInterval(countdown); };
  }, []);

  async function consultarSaldo(sim: number) {
    setBusy(true); fb('A consultar saldo SIM ' + sim + '…');
    try {
      if (!Native?.consultBalance) throw new Error('consultBalance indisponível');
      const r = await Native.consultBalance(sim);
      const txt = typeof r === 'string' ? r : (r?.balanceMb ?? r?.mb ?? r?.balance ?? r?.message ?? humanValue(r));
      if (sim === 1) setSim1(String(txt)); else setSim2(String(txt));
      fb('Saldo SIM ' + sim + ' atualizado.');
    } catch (e: any) { fb(e?.message || String(e), true); }
    finally { setBusy(false); }
  }

  async function guardarAutoEnvio() {
    setBusy(true); fb('A guardar auto-envio…');
    try {
      const token = await AsyncStorage.getItem('device_token');
      if (!token || !deviceId) throw new Error('Ativa o dispositivo primeiro');
      const r = await fetch(API_BASE_URL + '/v1/device/expiration-config', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}`, 'x-android-id': deviceId },
        body: JSON.stringify({ hour: hour.trim(), destination: dest.trim(), autoSend }),
      });
      const j = await r.json();
      if (!j?.ok && j?.ok !== undefined) throw new Error(j?.message || 'Falha');
      try { if (Native?.setAutoEnvio) await Native.setAutoEnvio(hour.trim(), dest.trim(), autoSend); } catch {}
      fb('Auto-envio guardado.');
    } catch (e: any) { fb(e?.message || String(e), true); }
    finally { setBusy(false); }
  }

  return (
    <View style={L.root}>
      <Header />
      {/* Banner token expirado (flag da revalidação SMS / 403) */}
      <TokenExpiredBanner />
      <ScrollView contentContainerStyle={L.scroll} keyboardShouldPersistTaps="handled">
        <MoreMenu />
        <Text style={L.h1}>Painel</Text>
        <View style={L.banner}><Text style={L.bannerT}>⏱ {expiraInfo}</Text></View>

        <Text style={L.section}>Resumo do dia</Text>
        <View style={L.stats}>
          <View style={L.stat}><Text style={L.statN}>{vendas}</Text><Text style={L.statL}>Vendas hoje</Text></View>
          <View style={L.stat}><Text style={L.statN}>{mbHoje}</Text><Text style={L.statL}>MB enviados</Text></View>
          <View style={L.stat}><Text style={L.statN}>{lucro}</Text><Text style={L.statL}>Lucro</Text></View>
        </View>

        <Text style={L.section}>Receita</Text>
        <View style={L.card}><Text style={L.statN}>{receita}</Text><Text style={L.statL}>Receita registada</Text></View>

        <Text style={L.section}>Saldo dos cartões SIM</Text>
        <View style={L.card}>
          <View style={L.kv}><Text style={L.kvL}>Saldo SIM 1</Text><Text style={L.kvV}>{sim1}</Text></View>
          <View style={L.kv}><Text style={L.kvL}>Saldo SIM 2</Text><Text style={L.kvV}>{sim2}</Text></View>
          <View style={L.row}>
            <Pressable style={L.btn} onPress={() => consultarSaldo(1)} disabled={busy}><Text style={L.btnT}>CONSULTAR SIM 1</Text></Pressable>
            <Pressable style={L.btn} onPress={() => consultarSaldo(2)} disabled={busy}><Text style={L.btnT}>CONSULTAR SIM 2</Text></Pressable>
          </View>
        </View>

        <Text style={L.section}>Atalhos</Text>
        <View style={L.row}>
          <Pressable style={L.btn} onPress={() => router.push('/(tabs)/operacoes')}><Text style={L.btnT}>Operações</Text></Pressable>
          <Pressable style={L.btn} onPress={() => router.push('/(tabs)/pedidos')}><Text style={L.btnT}>Pedidos</Text></Pressable>
          <Pressable style={L.btn} onPress={() => router.push('/(tabs)/config')}><Text style={L.btnT}>Config</Text></Pressable>
        </View>

        <Text style={L.section}>Auto-envio antes de expirar</Text>
        <View style={L.card}>
          <Text style={L.label}>Hora</Text>
          <TextInput style={L.input} value={hour} onChangeText={setHour} placeholder="17:00" placeholderTextColor="#555" />
          <Text style={L.label}>Destino</Text>
          <TextInput style={L.input} value={dest} onChangeText={setDest} keyboardType="phone-pad" placeholder="84xxxxxxx" placeholderTextColor="#555" />
          <Pressable style={[L.chip, autoSend && L.chipOn, { alignSelf: 'flex-start', marginBottom: 8 }]} onPress={() => setAutoSend(!autoSend)}>
            <Text style={[L.chipT, autoSend && L.chipTOn]}>{autoSend ? '● AUTO-ENVIO ON' : '○ AUTO-ENVIO OFF'}</Text>
          </Pressable>
          <Pressable style={L.btnPrimary} onPress={guardarAutoEnvio} disabled={busy}>
            {busy ? <ActivityIndicator color="#fff" /> : <Text style={L.btnPrimaryT}>GUARDAR AUTO-ENVIO</Text>}
          </Pressable>
        </View>

        <Text style={L.section}>Dispositivo</Text>
        <View style={L.card}>
          <Text style={L.cardTitle}>Identificação do dispositivo</Text>
          <View style={L.kv}><Text style={L.kvL}>Android ID</Text><Text style={L.kvV} selectable>{deviceId || '—'}</Text></View>
          <Pressable style={L.btn} onPress={async () => { if (!deviceId) return; try { await Native.copyToClipboard(String(deviceId)); setMsg('Copiado'); setErr(false); } catch { setMsg('Não foi possível copiar o Android ID.'); setErr(true); } }}><Text style={L.btnT}>COPIAR ANDROID ID</Text></Pressable>
        </View>

        <Text style={L.section}>Novidades</Text>
        <View style={L.card}>
          {novidades.length === 0 ? <Text style={L.kvL}>Sem novidades.</Text> : novidades.map((n) => (
            <Text key={n.id} style={{ color: '#ddd', marginBottom: 6, fontSize: 13 }}>{n.message}</Text>
          ))}
          <Pressable style={L.btn} onPress={() => router.push('/(tabs)/notificacoes')}><Text style={L.btnT}>Ver novidades</Text></Pressable>
        </View>

        <Text style={L.section}>Permissões do aparelho</Text>
        <View style={L.card}>
          <Text style={{ color: '#9bb89b', fontSize: 12, marginBottom: 10 }}>
            Activa tudo para o app trabalhar em segundo plano (USSD, SMS e bateria).
          </Text>
          <Text style={{ color: permAcc ? '#1a7f37' : '#b42318', marginBottom: 4, fontWeight: '700' }}>
            {permAcc ? '✅' : '❌'} Acessibilidade
          </Text>
          <Pressable style={[L.btnPrimary, { marginBottom: 10 }]} onPress={ativarAcessibilidade}>
            <Text style={L.btnPrimaryT}>ATIVAR ACESSIBILIDADE</Text>
          </Pressable>

          <Text style={{ color: permPhone ? '#1a7f37' : '#b42318', marginBottom: 4, fontWeight: '700' }}>
            {permPhone ? '✅' : '❌'} USSD / Telefone
          </Text>
          <Pressable style={[L.btnPrimary, { marginBottom: 10 }]} onPress={ativarUssd}>
            <Text style={L.btnPrimaryT}>ATIVAR USSD</Text>
          </Pressable>

          <Text style={{ color: permSms ? '#1a7f37' : '#b42318', marginBottom: 4, fontWeight: '700' }}>
            {permSms ? '✅' : '❌'} SMS (receber + ler)
          </Text>
          <Pressable style={[L.btnPrimary, { marginBottom: 10 }]} onPress={ativarSms}>
            <Text style={L.btnPrimaryT}>ATIVAR SMS</Text>
          </Pressable>

          <Text style={{ color: permBat ? '#1a7f37' : '#b42318', marginBottom: 4, fontWeight: '700' }}>
            {permBat ? '✅' : '❌'} Bateria sem restrições
          </Text>
          <Pressable style={[L.btnPrimary, { marginBottom: 6 }]} onPress={desativarRestricoesBateria}>
            <Text style={L.btnPrimaryT}>DESATIVAR RESTRIÇÕES DE BATERIA</Text>
          </Pressable>

          <Pressable style={[L.btn, { marginTop: 4 }]} onPress={refreshPerms}>
            <Text style={L.btnT}>ATUALIZAR ESTADO</Text>
          </Pressable>
        </View>

        {msg ? <Text style={err ? L.statusErr : L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}


function TokenExpiredBanner() {
  const [show, setShow] = React.useState(false);
  React.useEffect(() => {
    let alive = true;
    const check = async () => {
      try {
        const f = await AsyncStorage.getItem('token_expired_flag');
        let nativeExpired = false;
        try {
          const N = require('expo-modules-core').requireNativeModule('MozUssd');
          if (N?.getSmsConfig) {
            const st = await N.getSmsConfig();
            nativeExpired = !!(st?.tokenExpired);
          }
        } catch {}
        if (alive) setShow(f === '1' || nativeExpired);
      } catch {}
    };
    check();
    const id = setInterval(check, 15000);
    return () => { alive = false; clearInterval(id); };
  }, []);
  if (!show) return null;
  return (
    <Text style={{ color: '#b42318', fontWeight: '800', padding: 12, textAlign: 'center' }}>
      ⛔ Token expirado — associa outra vez no bot
    </Text>
  );
}
