import React, { useCallback, useEffect, useState } from 'react';
import { View, Text, StyleSheet, ScrollView, Pressable, TextInput, Alert, Linking } from 'react-native';
import { requireNativeModule } from 'expo-modules-core';
import { Header } from '../../src/ui';

const Native = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

type Tab = 'estado' | 'ussd' | 'sms' | 'manual';

export default function Operacoes() {
  const [tab, setTab] = useState<Tab>('manual');
  const [status, setStatus] = useState<any>(null);
  const [smsStatus, setSmsStatus] = useState<any>(null);
  const [chamadas, setChamadas] = useState('—');
  const [acess, setAcess] = useState('—');
  const [sessao, setSessao] = useState('Pronto');
  const [busy, setBusy] = useState(false);

  // Manual transfer
  const [mb, setMb] = useState('');
  const [num, setNum] = useState('');
  const [sim, setSim] = useState(1);
  // Credit
  const [creditVal, setCreditVal] = useState('');
  const [creditNum, setCreditNum] = useState('');
  const [creditSim, setCreditSim] = useState(1);
  // Stock
  const [stockRep, setStockRep] = useState('1');
  const [stockVal, setStockVal] = useState('');
  const [stockSim, setStockSim] = useState(1);
  // USSD test
  const [ussdCode, setUssdCode] = useState('*111#');

  const refresh = useCallback(async () => {
    if (!Native) return;
    try {
      const st = Native.getServiceStatus ? await Native.getServiceStatus() : await Native.getStatus?.();
      setStatus(st);
      setChamadas(st?.phonePermission ? 'Concedida' : 'Pendente');
      setAcess(st?.accessibility ? 'Ligada' : 'Desligada');
    } catch {}
    try {
      if (Native.getSmsConfig) setSmsStatus(await Native.getSmsConfig());
    } catch {}
  }, []);

  useEffect(() => { refresh(); }, [refresh]);

  async function grantPerms() {
    try {
      if (Native?.openAppSettings) await Native.openAppSettings();
      else await Linking.openSettings();
      Alert.alert('Permissões', 'Conceda Chamadas / Telefone nas definições se necessário.');
    } catch (e: any) {
      Alert.alert('Erro', e.message || String(e));
    }
  }

  async function openAcess() {
    try {
      if (Native?.openAccessibilitySettings) await Native.openAccessibilitySettings();
      else await Linking.sendIntent('android.settings.ACCESSIBILITY_SETTINGS');
      Alert.alert('Acessibilidade', 'Ative o serviço "Lacoste Auto" e volte à app.');
    } catch (e: any) {
      try { await Linking.openSettings(); } catch {}
      Alert.alert('Acessibilidade', e.message || 'Definições → Acessibilidade → Lacoste Auto.');
    }
  }

  async function consultar(s: number) {
    if (!Native?.consultBalance) {
      Alert.alert('Saldo', 'consultBalance indisponível neste build.');
      return;
    }
    setBusy(true);
    setSessao('A consultar…');
    try {
      const r = await Native.consultBalance(s);
      Alert.alert('Saldo SIM ' + s, typeof r === 'string' ? r : JSON.stringify(r));
      setSessao('Pronto');
    } catch (e: any) {
      setSessao('Erro');
      Alert.alert('Erro', e.message || String(e));
    } finally {
      setBusy(false);
    }
  }

  async function enviarMb() {
    const q = Number(mb);
    const n = num.trim();
    if (!q || q < 1 || !/^[0-9]{9}$/.test(n)) {
      Alert.alert('Dados', 'Indica MB válidos e número 9 dígitos (84/85).');
      return;
    }
    if (!Native?.sendManualTransfer) {
      Alert.alert('Transferência', 'sendManualTransfer indisponível (motor antigo).');
      return;
    }
    setBusy(true);
    setSessao('A enviar MB…');
    try {
      const r = await Native.sendManualTransfer(q, n, sim);
      Alert.alert('MB', typeof r === 'string' ? r : (r?.message || 'Pedido enviado'));
      setSessao('Pronto');
    } catch (e: any) {
      setSessao('Erro');
      Alert.alert('Erro', e.message || String(e));
    } finally {
      setBusy(false);
    }
  }

  async function enviarCredito() {
    const v = creditVal.trim();
    const n = creditNum.trim();
    if (!v || !/^[0-9]{9}$/.test(n)) {
      Alert.alert('Dados', 'Valor e número 9 dígitos.');
      return;
    }
    if (!Native?.sendCreditTransfer) {
      Alert.alert('Crédito', 'sendCreditTransfer indisponível.');
      return;
    }
    setBusy(true);
    try {
      const r = await Native.sendCreditTransfer(v, n, creditSim);
      Alert.alert('Crédito', typeof r === 'string' ? r : (r?.message || 'Enviado'));
    } catch (e: any) {
      Alert.alert('Erro', e.message || String(e));
    } finally {
      setBusy(false);
    }
  }

  async function executarStock() {
    const rep = Number(stockRep);
    const val = stockVal.trim();
    if (!Number.isInteger(rep) || rep < 1 || rep > 100 || !/^[0-9]{1,8}$/.test(val)) {
      Alert.alert('Stock', 'Repetições 1–100 e valor válido.');
      return;
    }
    if (!Native?.startStock) {
      Alert.alert('Stock', 'startStock indisponível (motor antigo).');
      return;
    }
    setBusy(true);
    setSessao('Stock…');
    try {
      const r = await Native.startStock(rep, val, stockSim);
      Alert.alert('Stock', typeof r === 'string' ? r : (r?.message || 'Iniciado'));
    } catch (e: any) {
      Alert.alert('Erro', e.message || String(e));
    } finally {
      setBusy(false);
      setSessao('Pronto');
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

  const tabs: { id: Tab; label: string }[] = [
    { id: 'manual', label: 'Manual' },
    { id: 'estado', label: 'Estado' },
    { id: 'ussd', label: 'Consulta' },
    { id: 'sms', label: 'SMS' },
  ];

  return (
    <View style={s.root}>
      <Header />
      <Text style={s.title}>Operações</Text>
      <View style={s.tabs}>
        {tabs.map((t) => (
          <Pressable key={t.id} onPress={() => setTab(t.id)} style={[s.tab, tab === t.id && s.tabOn]}>
            <Text style={[s.tabT, tab === t.id && s.tabTOn]}>{t.label}</Text>
          </Pressable>
        ))}
      </View>
      <ScrollView contentContainerStyle={s.content} showsVerticalScrollIndicator={false}>
        {tab === 'manual' && (
          <>
            <Text style={s.section}>TRANSFERÊNCIA MB</Text>
            <View style={s.card}>
              <Text style={s.cardTitle}>Enviar megas (motor antigo)</Text>
              <Text style={s.label}>Quantidade MB</Text>
              <TextInput style={s.input} value={mb} onChangeText={setMb} keyboardType="number-pad" placeholder="100" placeholderTextColor="#555" />
              <Text style={s.label}>Número destino</Text>
              <TextInput style={s.input} value={num} onChangeText={setNum} keyboardType="phone-pad" placeholder="84xxxxxxx" placeholderTextColor="#555" />
              <Text style={s.label}>SIM</Text>
              <View style={s.simRow}>
                <Pressable style={[s.simBtn, sim === 1 && s.simOn]} onPress={() => setSim(1)}><Text style={s.btnT}>SIM 1</Text></Pressable>
                <Pressable style={[s.simBtn, sim === 2 && s.simOn]} onPress={() => setSim(2)}><Text style={s.btnT}>SIM 2</Text></Pressable>
              </View>
              <Pressable style={[s.btn, s.btnPrimary]} onPress={enviarMb} disabled={busy}>
                <Text style={s.btnT}>{busy ? 'A enviar…' : 'ENVIAR MB'}</Text>
              </Pressable>
            </View>

            <Text style={s.section}>CRÉDITO</Text>
            <View style={s.card}>
              <Text style={s.cardTitle}>Transferir crédito MT</Text>
              <Text style={s.label}>Valor MT</Text>
              <TextInput style={s.input} value={creditVal} onChangeText={setCreditVal} keyboardType="decimal-pad" placeholder="50" placeholderTextColor="#555" />
              <Text style={s.label}>Número</Text>
              <TextInput style={s.input} value={creditNum} onChangeText={setCreditNum} keyboardType="phone-pad" placeholder="84xxxxxxx" placeholderTextColor="#555" />
              <View style={s.simRow}>
                <Pressable style={[s.simBtn, creditSim === 1 && s.simOn]} onPress={() => setCreditSim(1)}><Text style={s.btnT}>SIM 1</Text></Pressable>
                <Pressable style={[s.simBtn, creditSim === 2 && s.simOn]} onPress={() => setCreditSim(2)}><Text style={s.btnT}>SIM 2</Text></Pressable>
              </View>
              <Pressable style={[s.btn, s.btnPrimary]} onPress={enviarCredito} disabled={busy}>
                <Text style={s.btnT}>TRANSFERIR CRÉDITO</Text>
              </Pressable>
            </View>

            <Text style={s.section}>STOCK</Text>
            <View style={s.card}>
              <Text style={s.cardTitle}>Repetições de stock</Text>
              <Text style={s.label}>Repetições (1–100)</Text>
              <TextInput style={s.input} value={stockRep} onChangeText={setStockRep} keyboardType="number-pad" placeholderTextColor="#555" />
              <Text style={s.label}>Valor / pacote</Text>
              <TextInput style={s.input} value={stockVal} onChangeText={setStockVal} keyboardType="number-pad" placeholderTextColor="#555" />
              <View style={s.simRow}>
                <Pressable style={[s.simBtn, stockSim === 1 && s.simOn]} onPress={() => setStockSim(1)}><Text style={s.btnT}>SIM 1</Text></Pressable>
                <Pressable style={[s.simBtn, stockSim === 2 && s.simOn]} onPress={() => setStockSim(2)}><Text style={s.btnT}>SIM 2</Text></Pressable>
              </View>
              <Pressable style={[s.btn, s.btnPrimary]} onPress={executarStock} disabled={busy}>
                <Text style={s.btnT}>EXECUTAR STOCK</Text>
              </Pressable>
            </View>
          </>
        )}

        {tab === 'estado' && (
          <>
            <Text style={s.section}>PERMISSÕES E SERVIÇO</Text>
            <View style={s.card}>
              <View style={s.row}><Text style={s.rowL}>Chamadas</Text><Text style={s.rowV}>{chamadas}</Text></View>
              <View style={s.div} />
              <View style={s.row}><Text style={s.rowL}>Acessibilidade</Text><Text style={s.rowV}>{acess}</Text></View>
              <View style={s.div} />
              <View style={s.row}><Text style={s.rowL}>Sessão</Text><Text style={s.rowV}>{sessao}</Text></View>
              <Pressable style={s.btn} onPress={grantPerms}><Text style={s.btnT}>CONCEDER PERMISSÕES</Text></Pressable>
              <Pressable style={s.btn} onPress={openAcess}><Text style={s.btnT}>ABRIR ACESSIBILIDADE</Text></Pressable>
              <Pressable style={s.btn} onPress={refresh}><Text style={s.btnT}>ATUALIZAR ESTADO</Text></Pressable>
            </View>
          </>
        )}

        {tab === 'ussd' && (
          <>
            <Text style={s.section}>CONSULTAR SALDO</Text>
            <View style={s.card}>
              <Text style={s.sub}>Usa UssdTransferManager (motor antigo). Não usa startSession bloqueado.</Text>
              <View style={s.simRow}>
                <Pressable style={s.btn} onPress={() => consultar(1)} disabled={busy}><Text style={s.btnT}>CONSULTAR SIM 1</Text></Pressable>
                <Pressable style={s.btn} onPress={() => consultar(2)} disabled={busy}><Text style={s.btnT}>CONSULTAR SIM 2</Text></Pressable>
              </View>
            </View>
          </>
        )}

        {tab === 'sms' && (
          <>
            <Text style={s.section}>SMS E FILA</Text>
            <View style={s.card}>
              <Text style={s.sub}>
                Encaminhamento: {smsStatus?.paymentEnabled || smsStatus?.enabled ? 'Ativo' : 'Pausado'}
              </Text>
              <Pressable style={s.btn} onPress={processSms}><Text style={s.btnT}>PROCESSAR FILA</Text></Pressable>
              <Pressable style={s.btn} onPress={clearSmsHist}><Text style={s.btnT}>LIMPAR HISTÓRICO SMS</Text></Pressable>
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
  section: { color: '#888', fontSize: 11, fontWeight: '800', letterSpacing: 1.2, marginTop: 8, marginBottom: 6 },
  tabs: { flexDirection: 'row', marginHorizontal: 16, marginBottom: 12, backgroundColor: '#1a1a1a', borderRadius: 12, padding: 4 },
  tab: { flex: 1, paddingVertical: 10, alignItems: 'center', borderRadius: 10 },
  tabOn: { backgroundColor: '#2a2a2a' },
  tabT: { color: '#888', fontSize: 12, fontWeight: '600' },
  tabTOn: { color: '#fff' },
  content: { paddingHorizontal: 16, paddingBottom: 30 },
  card: { backgroundColor: '#111', borderWidth: 1, borderColor: '#222', borderRadius: 16, padding: 16, marginBottom: 8 },
  cardTitle: { color: '#fff', fontSize: 16, fontWeight: '700', marginBottom: 10 },
  sub: { color: '#999', fontSize: 13, lineHeight: 19, marginBottom: 8 },
  row: { flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 11 },
  rowL: { color: '#ccc', fontSize: 14 },
  rowV: { color: '#888', fontSize: 13 },
  div: { height: 1, backgroundColor: '#222' },
  btn: { marginTop: 10, backgroundColor: '#1f1f1f', borderWidth: 1, borderColor: '#333', borderRadius: 12, padding: 13, alignItems: 'center', flex: 1 },
  btnPrimary: { backgroundColor: '#1a1010', borderColor: '#e53935' },
  btnT: { color: '#fff', fontWeight: '700', fontSize: 13 },
  label: { color: '#999', fontSize: 12, fontWeight: '600', marginTop: 8, marginBottom: 5 },
  input: { backgroundColor: '#0d0d0d', borderWidth: 1, borderColor: '#2a2a2a', borderRadius: 10, padding: 12, color: '#fff', fontSize: 14 },
  simRow: { flexDirection: 'row', gap: 8, marginBottom: 4 },
  simBtn: { flex: 1, backgroundColor: '#1f1f1f', borderWidth: 1, borderColor: '#333', borderRadius: 10, padding: 12, alignItems: 'center' },
  simOn: { borderColor: '#e53935', backgroundColor: '#1a1010' },
});
