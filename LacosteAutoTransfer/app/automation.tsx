import React, { useEffect, useState } from 'react';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { Alert, ScrollView, Text, TextInput, TouchableOpacity, StyleSheet } from 'react-native';
import { requireNativeModule } from 'expo-modules-core';
import { API_BASE_URL } from '../src/api';
import { humanValue } from '../src/format';
import { copyText } from '../src/clipboard';

const Native = requireNativeModule('MozUssd');

export default function Automation() {
  const baseUrl = API_BASE_URL;
  const [deviceId, setDeviceId] = useState('');
  const [deviceToken, setDeviceToken] = useState('');
  const [enabled, setEnabled] = useState(false);
  const [status, setStatus] = useState<any>(null);
  const [busy, setBusy] = useState(false);
  const [copyMsg, setCopyMsg] = useState('');

  async function refresh() {
    try {
      const [config, remote, executor, history] = await Promise.all([
        Native.getRemoteConfig(),
        Native.getRemoteStatus(),
        Native.getOrderExecutorStatus ? Native.getOrderExecutorStatus() : Promise.resolve({ available: false, message: 'Atualiza a aplicação para obter o estado do executor.' }),
        Native.getOrderHistory ? Native.getOrderHistory() : Promise.resolve([]),
      ]);
      setStatus({ config, remote, executor, history });
    } catch (e: any) {
      Alert.alert('Automação', e.message || String(e));
    }
  }

  useEffect(() => {
    (async () => {
      const [u, id, t, en] = await AsyncStorage.multiGet(['api_url', 'device_id', 'device_token', 'remote_enabled']);
      await AsyncStorage.setItem('api_url', API_BASE_URL);
      if (id[1]) setDeviceId(id[1]);
      if (t[1]) setDeviceToken(t[1]);
      if (en[1] === '1') setEnabled(true);
      // Auto-fill Android ID from native when empty
      try {
        if (!id[1] && Native.getAndroidId) {
          const aid = await Native.getAndroidId();
          if (aid) setDeviceId(String(aid));
        }
      } catch (_) {}
      await refresh();
    })();
  }, []);

  async function save(forceEnabled?: boolean) {
    const useEnabled = forceEnabled !== undefined ? forceEnabled : enabled;
    const url = API_BASE_URL;
    if (!/^https?:\/\//i.test(url) || deviceId.trim().length < 8 || deviceToken.trim().length < 16) {
      return Alert.alert(
        'Dados inválidos',
        'Usa URL da API (http ou https), Android ID com pelo menos 8 caracteres e o token gerado pelo bot ao associar.'
      );
    }
    setBusy(true);
    try {
      await AsyncStorage.multiSet([
        ['api_url', url],
        ['device_id', deviceId.trim()],
        ['device_token', deviceToken.trim()],
        ['remote_enabled', useEnabled ? '1' : '0'],
      ]);
      const result = await Native.configureRemote(
        JSON.stringify({
          baseUrl: url,
          deviceId: deviceId.trim(),
          deviceToken: deviceToken.trim(),
          enabled: useEnabled,
          name: 'LACOSTE AUTO',
        })
      );
      setEnabled(useEnabled);
      setStatus({ config: result, status: await Native.getRemoteStatus() });
      Alert.alert(
        useEnabled ? 'Automação ATIVA' : 'Configuração guardada',
        useEnabled
          ? 'O telefone vai procurar pedidos deste dispositivo na API e executar USSD automaticamente.'
          : 'Configuração guardada em modo pausado. Ativa a automação para executar pedidos do grupo.'
      );
    } catch (e: any) {
      Alert.alert('Erro de configuração', e.message || String(e));
    } finally {
      setBusy(false);
    }
  }

  return (
    <ScrollView contentContainerStyle={s.page}>
      <Text style={s.title}>⚙️ AUTOMAÇÃO USSD REMOTA</Text>
      <Text style={s.info}>
        Liga o telefone à API e ao grupo WhatsApp. Depois de .associardispositivo no bot, cola o token aqui, guarda e
        ativa a automação. Pedidos .enviar / .stock / .saldo do grupo associado serão executados neste aparelho.
      </Text>
      <Text style={s.label}>URL base da API</Text>
      <Text selectable style={s.input}>{API_BASE_URL}</Text>
      <Text style={s.label}>Android ID (copiar no app / bot)</Text>
      <TextInput value={deviceId} onChangeText={setDeviceId} autoCapitalize="none" style={s.input} /><TouchableOpacity style={s.secondary} onPress={async()=>{try{await copyText(deviceId);setCopyMsg('Copiado');}catch(e:any){setCopyMsg(e?.message||'Falha ao copiar.');}}}><Text style={s.buttonText}>COPIAR ANDROID ID</Text></TouchableOpacity>{copyMsg?<Text style={s.info}>{copyMsg}</Text>:null}
      <Text style={s.label}>Token do dispositivo (enviado pelo bot ao associar)</Text>
      <TextInput value={deviceToken} onChangeText={setDeviceToken} secureTextEntry autoCapitalize="none" style={s.input} />
      <TouchableOpacity style={s.button} onPress={() => save()} disabled={busy}>
        <Text style={s.buttonText}>{busy ? 'A guardar…' : 'Guardar configuração'}</Text>
      </TouchableOpacity>
      <TouchableOpacity
        style={[s.secondary, enabled ? s.on : null]}
        onPress={() => save(!enabled)}
        disabled={busy}
      >
        <Text style={s.secondaryText}>{enabled ? '⏸ Pausar automação' : '▶ Ativar automação'}</Text>
      </TouchableOpacity>
      <TouchableOpacity style={s.secondary} onPress={() => Native.openAccessibilitySettings()}>
        <Text style={s.secondaryText}>Ativar serviço de Acessibilidade</Text>
      </TouchableOpacity>
      <TouchableOpacity style={s.secondary} onPress={refresh}>
        <Text style={s.secondaryText}>Atualizar estado</Text>
      </TouchableOpacity>
      <Text style={s.section}>Estado do executor de pedidos</Text>
      <Text style={s.info}>O executor apresenta a fase atual, o pedido em curso e erros reais de comunicação. A consulta à API continua no intervalo de 5 segundos; a velocidade das etapas USSD não é alterada.</Text>
      <Text style={s.info}>{status ? humanValue({ config: status.config, remote: status.remote, executor: status.executor }) : 'A carregar…'}</Text>
      <Text style={s.section}>Últimos relatórios</Text>
      <Text style={s.info}>{status?.history?.length ? humanValue(status.history) : 'Ainda não existem resultados confirmados pelo servidor neste dispositivo.'}</Text>
    </ScrollView>
  );
}

const s = StyleSheet.create({
  page: { padding: 18, gap: 13, backgroundColor: '#0b151d', flexGrow: 1 },
  title: { fontSize: 23, fontWeight: '900', color: '#a6d83b' },
  info: { color: '#cbd5e1', lineHeight: 21 },
  label: { color: '#e2e8f0', fontWeight: '700' },
  input: { backgroundColor: '#15232d', borderColor: '#29404d', borderWidth: 1, borderRadius: 10, padding: 13, color: '#fff' },
  button: { backgroundColor: '#a6d83b', padding: 15, borderRadius: 10, alignItems: 'center' },
  buttonText: { color: '#07120a', fontWeight: '900' },
  secondary: { backgroundColor: '#203440', padding: 14, borderRadius: 10, alignItems: 'center' },
  on: { backgroundColor: '#3f6212' },
  secondaryText: { color: '#fff', fontWeight: '700' },
  section: { color: '#a6d83b', fontSize: 17, fontWeight: '800', marginTop: 8 },
});
