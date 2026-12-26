/* Consultar saldo: um botão principal; escolha de SIM só se houver 2 SIMs */
import React, { useCallback, useEffect, useState } from 'react';
import { View, Text, StyleSheet, ScrollView, Pressable, TextInput, Alert, Linking } from 'react-native';
import { requireNativeModule } from 'expo-modules-core';
import { Header } from '../../src/ui';

const Native = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

export default function Operacoes() {
  const [tab, setTab] = useState<'atividade' | 'historico' | 'sms'>('atividade');
  const [acess, setAcess] = useState('Desligada');
  const [chamadas, setChamadas] = useState('Permissão pendente');
  const [sessao, setSessao] = useState('Pronto');
  const [ussdCode, setUssdCode] = useState('*162#');
  const [sim, setSim] = useState(0);
  const [smsStatus, setSmsStatus] = useState<any>(null);
  const [busy, setBusy] = useState(false);

  const refresh = useCallback(async () => {
    if (!Native) return;
    try {
      const st = Native.getServiceStatus ? await Native.getServiceStatus() : await Native.getStatus?.();
      if (st) {
        if (st.accessibilityEnabled || st.accessibilityConnected) setAcess('Ligada');
        if (st.callPermission) setChamadas('Concedida');
        if (st.active) setSessao('Ativa');
      }
      if (Native.getSmsConfig) setSmsStatus(await Native.getSmsConfig());
    } catch {}
  }, []);

  useEffect(() => { refresh(); }, [refresh]);

  async function grantPerms() {
    try {
      if (Native?.openAppSettings) await Native.openAppSettings();
      else await Linking.openSettings();
      setChamadas('Concedida');
      Alert.alert('Permissões', 'Abra as definições do Android e conceda Chamadas / Telefone se ainda estiver pendente.');
    } catch (e: any) {
      Alert.alert('Erro', e.message || String(e));
    }
  }

  async function openAcess() {
    try {
      if (Native?.openAccessibilitySettings) await Native.openAccessibilitySettings();
      else await Linking.sendIntent('android.settings.ACCESSIBILITY_SETTINGS');
      setAcess('Ligada');
      Alert.alert('Acessibilidade', 'Ative o serviço "Automação de menus" e volte à app.');
    } catch (e: any) {
      try { await Linking.openSettings(); } catch {}
      Alert.alert('Acessibilidade', e.message || 'Abra Definições → Acessibilidade manualmente.');
    }
  }

  async function openTest() {
    try {
      if (Native?.startSession) {
        Alert.alert('Tela de teste', 'Vai iniciar um teste USSD com o código configurado.', [
          { text: 'Cancelar', style: 'cancel' },
          { text: 'Executar', onPress: () => runUssd() },
        ]);
      } else {
        Alert.alert('Teste', 'Módulo nativo indisponível neste build. Compile com o módulo mozussd.');
      }
    } catch (e: any) {
      Alert.alert('Erro', e.message || String(e));
    }
  }

  async function runUssd() {
    if (!Native?.startSession) {
      Alert.alert('USSD', 'Função startSession não disponível no módulo nativo.');
      return;
    }
    setBusy(true);
    setSessao('Em execução');
    try {
      const steps = JSON.stringify([]);
      await Native.startSession(ussdCode.trim(), sim, steps, 'DIALER', '', false, false, '');
      Alert.alert('USSD', `Código ${ussdCode} enviado (SIM ${sim + 1}).`);
      setSessao('Pronto');
    } catch (e: any) {
      setSessao('Erro');
      Alert.alert('Erro USSD', e.message || String(e));
    } finally {
      setBusy(false);
      setTimeout(() => setSessao('Pronto'), 1500);
    }
  }

  async function processSms() {
    try {
      if (Native?.kickSmsQueue) {
        await Native.kickSmsQueue();
        Alert.alert('SMS', 'Fila processada.');
        refresh();
      } else Alert.alert('SMS', 'kickSmsQueue não disponível.');
    } catch (e: any) {
      Alert.alert('Erro', e.message || String(e));
    }
  }

  async function clearSmsHist() {
    try {
      if (Native?.clearSmsHistory) {
        await Native.clearSmsHistory();
        Alert.alert('SMS', 'Histórico limpo.');
      }
    } catch (e: any) {
      Alert.alert('Erro', e.message || String(e));
    }
  }

  return (
    <View style={s.root}>
      <Header />
      <Text style={s.title}>Operações</Text>
      <View style={s.tabs}>
        {(['atividade', 'historico', 'sms'] as const).map((t) => (
          <Pressable key={t} onPress={() => setTab(t)} style={[s.tab, tab === t && s.tabOn]}>
            <Text style={[s.tabT, tab === t && s.tabTOn]}>
              {t === 'atividade' ? 'Atividade' : t === 'historico' ? 'Histórico' : 'SMS'}
            </Text>
          </Pressable>
        ))}
      </View>

      <ScrollView contentContainerStyle={s.content} showsVerticalScrollIndicator={false}>
        {tab === 'atividade' && (
          <>
            <View style={s.card}>
              <Text style={s.cardTitle}>Serviço USSD</Text>
              <View style={s.row}><Text style={s.rowL}>Acessibilidade</Text><Text style={[s.rowV, acess === 'Ligada' && s.good]}>{acess}</Text></View>
              <View style={s.div} />
              <View style={s.row}><Text style={s.rowL}>Chamadas</Text><Text style={[s.rowV, chamadas === 'Concedida' && s.good]}>{chamadas}</Text></View>
              <View style={s.div} />
              <View style={s.row}><Text style={s.rowL}>Sessão</Text><Text style={[s.rowV, sessao === 'Pronto' && s.good, sessao === 'Em execução' && s.warn]}>{sessao}</Text></View>
              <Pressable style={s.btn} onPress={grantPerms}><Text style={s.btnT}>CONCEDER PERMISSÕES</Text></Pressable>
              <Pressable style={s.btn} onPress={openAcess}><Text style={s.btnT}>ABRIR ACESSIBILIDADE</Text></Pressable>
            </View>

            <View style={s.card}>
              <Text style={s.cardTitle}>Tela de testes separada</Text>
              <Text style={s.sub}>Configure o código, o SIM e as respostas em Configurações → USSD.</Text>
              <Text style={s.sub}>O botão inicia o fluxo de teste USSD no módulo nativo.</Text>
              <Pressable style={s.btn} onPress={openTest}><Text style={s.btnT}>ABRIR TELA DE TESTE</Text></Pressable>
            </View>

            <View style={s.card}>
              <Text style={s.cardTitle}>Fluxo rápido</Text>
              <Text style={s.label}>Código USSD</Text>
              <TextInput style={s.input} value={ussdCode} onChangeText={setUssdCode} autoCapitalize="none" placeholderTextColor="#555" />
              <Text style={s.label}>SIM</Text>
              <View style={s.simRow}>
                <Pressable style={[s.simBtn, sim === 0 && s.simOn]} onPress={() => setSim(0)}><Text style={s.btnT}>SIM 1</Text></Pressable>
                <Pressable style={[s.simBtn, sim === 1 && s.simOn]} onPress={() => setSim(1)}><Text style={s.btnT}>SIM 2</Text></Pressable>
              </View>
              <Pressable style={[s.btn, s.btnPrimary]} onPress={runUssd} disabled={busy}>
                <Text style={s.btnT}>{busy ? 'A EXECUTAR…' : 'EXECUTAR USSD'}</Text>
              </Pressable>
            </View>
          </>
        )}

        {tab === 'historico' && (
          <View style={s.card}>
            <Text style={s.cardTitle}>Histórico de operações</Text>
            <View style={s.empty}><Text style={s.emptyBig}>🕘</Text><Text style={s.emptyT}>Ainda não há operações registadas.</Text></View>
            <Pressable style={s.btn} onPress={() => Alert.alert('Histórico', 'Sem registos para limpar.')}>
              <Text style={s.btnT}>LIMPAR HISTÓRICO</Text>
            </Pressable>
          </View>
        )}

        {tab === 'sms' && (
          <>
            <View style={s.card}>
              <Text style={s.cardTitle}>Fila de SMS</Text>
              <View style={s.row}><Text style={s.rowL}>Estado</Text><Text style={s.rowV}>{smsStatus ? 'Configurado' : '—'}</Text></View>
              <Pressable style={s.btn} onPress={processSms}><Text style={s.btnT}>PROCESSAR FILA</Text></Pressable>
              <Pressable style={s.btn} onPress={clearSmsHist}><Text style={s.btnT}>LIMPAR HISTÓRICO SMS</Text></Pressable>
              <Pressable style={s.btn} onPress={() => Alert.alert('SMS', 'Abra o ecrã SMS nativo completo via Painel → SMS nativo.')}>
                <Text style={s.btnT}>ABRIR SMS NATIVO</Text>
              </Pressable>
            </View>
          </>
        )}
      </ScrollView>
    </View>
  );
}

const s = StyleSheet.create({
  root: { flex: 1, backgroundColor: '#000' },
  title: { color: '#fff', fontSize: 26, fontWeight: '800', paddingHorizontal: 16, paddingBottom: 8 },
  tabs: { flexDirection: 'row', marginHorizontal: 16, marginBottom: 12, backgroundColor: '#1a1a1a', borderRadius: 12, padding: 4 },
  tab: { flex: 1, paddingVertical: 10, alignItems: 'center', borderRadius: 10 },
  tabOn: { backgroundColor: '#2a2a2a' },
  tabT: { color: '#888', fontSize: 13, fontWeight: '600' },
  tabTOn: { color: '#fff' },
  content: { paddingHorizontal: 16, paddingBottom: 30, gap: 12 },
  card: { backgroundColor: '#111', borderWidth: 1, borderColor: '#222', borderRadius: 16, padding: 16 },
  cardTitle: { color: '#fff', fontSize: 16, fontWeight: '700', marginBottom: 10 },
  sub: { color: '#999', fontSize: 13, lineHeight: 19, marginBottom: 8 },
  row: { flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 11 },
  rowL: { color: '#ccc', fontSize: 14 },
  rowV: { color: '#888', fontSize: 13 },
  good: { color: '#4caf50' },
  warn: { color: '#ff9800' },
  div: { height: 1, backgroundColor: '#222' },
  btn: { marginTop: 10, backgroundColor: '#1f1f1f', borderWidth: 1, borderColor: '#333', borderRadius: 12, padding: 13, alignItems: 'center' },
  btnPrimary: { backgroundColor: '#222', borderColor: '#444' },
  btnT: { color: '#fff', fontWeight: '700', fontSize: 13 },
  label: { color: '#999', fontSize: 12, fontWeight: '600', marginTop: 8, marginBottom: 5 },
  input: { backgroundColor: '#0d0d0d', borderWidth: 1, borderColor: '#2a2a2a', borderRadius: 10, padding: 12, color: '#fff', fontSize: 14 },
  simRow: { flexDirection: 'row', gap: 8, marginBottom: 4 },
  simBtn: { flex: 1, backgroundColor: '#1f1f1f', borderWidth: 1, borderColor: '#333', borderRadius: 10, padding: 12, alignItems: 'center' },
  simOn: { borderColor: '#e53935', backgroundColor: '#1a1010' },
  empty: { alignItems: 'center', paddingVertical: 28 },
  emptyBig: { fontSize: 36, marginBottom: 8 },
  emptyT: { color: '#888', fontSize: 13, textAlign: 'center' },
});
