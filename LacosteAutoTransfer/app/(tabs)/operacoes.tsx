import React, { useCallback, useEffect, useState } from 'react';
import { View, Text, ScrollView, Pressable, TextInput, ActivityIndicator, Linking } from 'react-native';
import { requireNativeModule } from 'expo-modules-core';
import { Header, layout as L } from '../../src/ui';
import { MoreMenu } from '../../src/navLinks';
import { humanValue } from '../../src/format';

const Native: any = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();
type Tab = 'Manual' | 'Estado' | 'Consulta' | 'SMS';

export default function Operacoes() {
  const [tab, setTab] = useState<Tab>('Manual');
  const [status, setStatus] = useState<any>(null);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState(false);
  const [busy, setBusy] = useState(false);
  const [mb, setMb] = useState('');
  const [num, setNum] = useState('');
  const [sim, setSim] = useState(1);
  const [creditVal, setCreditVal] = useState('');
  const [creditNum, setCreditNum] = useState('');
  const [creditSim, setCreditSim] = useState(1);
  const [stockRep, setStockRep] = useState('1');
  const [stockVal, setStockVal] = useState('');
  const [stockSim, setStockSim] = useState(1);
  const [fixed1, setFixed1] = useState('');
  const [fixed2, setFixed2] = useState('');
  const [saldo1, setSaldo1] = useState('—');
  const [saldo2, setSaldo2] = useState('—');

  const fb = (t: string, isErr = false) => { setMsg(t); setErr(isErr); };
  const refresh = useCallback(async () => {
    try {
      const st = Native?.getServiceStatus ? await Native.getServiceStatus() : await Native?.getStatus?.();
      setStatus(st);
    } catch {}
  }, []);
  useEffect(() => { refresh(); (async () => { try { const n = await Native?.getFixedNumbers?.(); setFixed1(String(n?.sim1 || '')); setFixed2(String(n?.sim2 || '')); } catch {} })(); }, [refresh]);

  function SimRow({ v, set }: { v: number; set: (n: number) => void }) {
    return (
      <View style={[L.row, { marginBottom: 8 }]}>
        <Pressable style={[L.chip, v === 1 && L.chipOn]} onPress={() => set(1)}><Text style={[L.chipT, v === 1 && L.chipTOn]}>SIM 1</Text></Pressable>
        <Pressable style={[L.chip, v === 2 && L.chipOn]} onPress={() => set(2)}><Text style={[L.chipT, v === 2 && L.chipTOn]}>SIM 2</Text></Pressable>
      </View>
    );
  }

  async function enviarMb() {
    const q = Number(mb); const n = num.replace(/\D/g, '');
    if (!q || n.length < 9) { fb('MB e número 9 dígitos.', true); return; }
    if (!Native?.sendManualTransfer) { fb('sendManualTransfer indisponível', true); return; }
    setBusy(true); fb('A enviar MB…');
    try { const r = await Native.sendManualTransfer(q, n, sim); fb(typeof r === 'string' ? r : (r?.message || 'MB enviado')); }
    catch (e: any) { fb(e?.message || String(e), true); }
    finally { setBusy(false); }
  }
  async function transferirCredito() {
    const n = creditNum.replace(/\D/g, '');
    if (!creditVal || n.length < 9) { fb('Valor e número.', true); return; }
    if (!Native?.sendCreditTransfer) { fb('sendCreditTransfer indisponível', true); return; }
    setBusy(true); fb('A transferir crédito…');
    try { const r = await Native.sendCreditTransfer(creditVal, n, creditSim); fb(typeof r === 'string' ? r : (r?.message || 'Crédito OK')); }
    catch (e: any) { fb(e?.message || String(e), true); }
    finally { setBusy(false); }
  }
  async function executarStock() {
    const fixed = stockSim === 1 ? fixed1 : fixed2;
    if (!/^8[45]\d{7}$/.test(fixed.replace(/\D/g, ''))) { fb('Define primeiro o número fixo do SIM ' + stockSim + ' nesta tela e guarda.', true); return; }
    if (!Native?.startStock) { fb('startStock indisponível', true); return; }
    setBusy(true); fb('A executar stock…');
    try { const r = await Native.startStock(Number(stockRep) || 1, stockVal, stockSim); fb(typeof r === 'string' ? r : (r?.message || 'Stock iniciado')); }
    catch (e: any) { fb(e?.message || String(e), true); }
    finally { setBusy(false); }
  }
  async function consultar(s: number) {
    setBusy(true); fb('A consultar SIM ' + s + '…');
    try {
      if (!Native?.consultBalance) throw new Error('consultBalance indisponível');
      const r = await Native.consultBalance(s);
      const t = typeof r === 'string' ? r : (r?.balanceMb ?? r?.mb ?? r?.message ?? humanValue(r));
      if (s === 1) setSaldo1(String(t)); else setSaldo2(String(t));
      fb('SIM ' + s + ' atualizado');
    } catch (e: any) { fb(e?.message || String(e), true); }
    finally { setBusy(false); }
  }

  return (
    <View style={L.root}>
      <Header subtitle="Operações manuais" />
      <ScrollView contentContainerStyle={L.scroll} keyboardShouldPersistTaps="handled">
        <MoreMenu />
        <Text style={L.h1}>Operações</Text>
        <View style={[L.row, { marginBottom: 12, flexWrap: 'wrap' }]}>
          {(['Manual', 'Estado', 'Consulta', 'SMS'] as Tab[]).map((t) => (
            <Pressable key={t} style={[L.chip, tab === t && L.chipOn]} onPress={() => setTab(t)}>
              <Text style={[L.chipT, tab === t && L.chipTOn]}>{t}</Text>
            </Pressable>
          ))}
        </View>

        {tab === 'Manual' && (
          <>
            <Text style={L.section}>Transferência MB</Text>
            <View style={L.card}>
              <Text style={L.cardTitle}>Enviar megas</Text>
              <Text style={L.label}>Quantidade (MB)</Text>
              <TextInput style={L.input} value={mb} onChangeText={setMb} keyboardType="number-pad" placeholderTextColor="#555" placeholder="1024" />
              <Text style={L.label}>Número destino</Text>
              <TextInput style={L.input} value={num} onChangeText={setNum} keyboardType="phone-pad" placeholderTextColor="#555" placeholder="84xxxxxxx" />
              <SimRow v={sim} set={setSim} />
              <Pressable style={L.btnPrimary} onPress={enviarMb} disabled={busy}>
                {busy ? <ActivityIndicator color="#fff" /> : <Text style={L.btnPrimaryT}>ENVIAR MB</Text>}
              </Pressable>
            </View>
            <Text style={L.section}>Crédito</Text>
            <View style={L.card}>
              <Text style={L.cardTitle}>Transferir crédito MT</Text>
              <Text style={L.label}>Valor (MT)</Text>
              <TextInput style={L.input} value={creditVal} onChangeText={setCreditVal} keyboardType="number-pad" placeholderTextColor="#555" placeholder="50" />
              <Text style={L.label}>Número destino</Text>
              <TextInput style={L.input} value={creditNum} onChangeText={setCreditNum} keyboardType="phone-pad" placeholderTextColor="#555" placeholder="84xxxxxxx" />
              <SimRow v={creditSim} set={setCreditSim} />
              <Pressable style={L.btnPrimary} onPress={transferirCredito} disabled={busy}><Text style={L.btnPrimaryT}>TRANSFERIR CRÉDITO</Text></Pressable>
            </View>
            <Text style={L.section}>Stock</Text>
            <View style={L.card}>
              <Text style={L.cardTitle}>Repetições de stock</Text>
              <Text style={L.label}>Repetições</Text>
              <TextInput style={L.input} value={stockRep} onChangeText={setStockRep} keyboardType="number-pad" placeholderTextColor="#555" />
              <Text style={L.label}>Valor / pacote</Text>
              <TextInput style={L.input} value={stockVal} onChangeText={setStockVal} placeholderTextColor="#555" placeholder="1024" />
              <SimRow v={stockSim} set={setStockSim} />
              <Text style={L.label}>Número fixo SIM {stockSim}</Text>
              <TextInput style={L.input} value={stockSim === 1 ? fixed1 : fixed2} onChangeText={stockSim === 1 ? setFixed1 : setFixed2} keyboardType="phone-pad" placeholder="84xxxxxxx" placeholderTextColor="#555" />
              <Pressable style={[L.btn, { marginBottom: 8 }]} onPress={async () => { try { const v = (stockSim === 1 ? fixed1 : fixed2).replace(/\D/g, ''); const ok = await Native?.setFixedNumber?.(stockSim, v); if (ok === false) throw new Error('Número inválido. Usa 9 dígitos começando por 84 ou 85.'); fb('Número fixo SIM ' + stockSim + ' guardado.'); } catch (e: any) { fb(e?.message || String(e), true); } }}><Text style={L.btnT}>GUARDAR NÚMERO FIXO SIM {stockSim}</Text></Pressable>
              <Pressable style={L.btnRed} onPress={executarStock} disabled={busy}><Text style={L.btnT}>EXECUTAR STOCK</Text></Pressable>
            </View>
          </>
        )}

        {tab === 'Estado' && (
          <>
            <Text style={L.section}>Permissões e serviço</Text>
            <View style={L.card}>
              <View style={L.kv}><Text style={L.kvL}>Acessibilidade</Text><Text style={L.kvV}>{status?.accessibility ? 'Ligada' : 'Desligada'}</Text></View>
              <View style={L.kv}><Text style={L.kvL}>Telefone</Text><Text style={L.kvV}>{status?.phonePermission ? 'OK' : 'Pendente'}</Text></View>
              <View style={L.kv}><Text style={L.kvL}>Monitor</Text><Text style={L.kvV}>{status?.monitorRunning ? 'Ativo' : 'Parado'}</Text></View>
              <Pressable style={L.btnPrimary} onPress={async () => {
                try { if (Native?.requestPhonePermission) await Native.requestPhonePermission(); if (Native?.requestSmsPermissions) await Native.requestSmsPermissions(); fb('Permissões pedidas'); refresh(); }
                catch (e: any) { fb(e?.message || String(e), true); }
              }}><Text style={L.btnPrimaryT}>CONCEDER PERMISSÕES</Text></Pressable>
              <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => {
                try { if (Native?.openAccessibilitySettings) await Native.openAccessibilitySettings(); else await Linking.openSettings(); fb('Abre Lacoste Auto nas Acessibilidades'); }
                catch (e: any) { fb(e?.message || String(e), true); }
              }}><Text style={L.btnT}>ABRIR ACESSIBILIDADE</Text></Pressable>
              <Pressable style={[L.btn, { marginTop: 8 }]} onPress={refresh}><Text style={L.btnT}>ATUALIZAR ESTADO</Text></Pressable>
            </View>
          </>
        )}

        {tab === 'Consulta' && (
          <>
            <Text style={L.section}>Consultar saldo</Text>
            <View style={L.card}>
              <View style={L.kv}><Text style={L.kvL}>SIM 1</Text><Text style={L.kvV}>{saldo1}</Text></View>
              <View style={L.kv}><Text style={L.kvL}>SIM 2</Text><Text style={L.kvV}>{saldo2}</Text></View>
              <View style={L.row}>
                <Pressable style={L.btn} onPress={() => consultar(1)}><Text style={L.btnT}>CONSULTAR SIM 1</Text></Pressable>
                <Pressable style={L.btn} onPress={() => consultar(2)}><Text style={L.btnT}>CONSULTAR SIM 2</Text></Pressable>
              </View>
            </View>
          </>
        )}

        {tab === 'SMS' && (
          <>
            <Text style={L.section}>SMS e fila</Text>
            <View style={L.card}>
              <Pressable style={L.btnPrimary} onPress={async () => {
                try { if (Native?.kickSmsQueue) { await Native.kickSmsQueue(); fb('Fila processada'); } else fb('kickSmsQueue indisponível', true); }
                catch (e: any) { fb(e?.message || String(e), true); }
              }}><Text style={L.btnPrimaryT}>PROCESSAR FILA</Text></Pressable>
              <Pressable style={[L.btn, { marginTop: 8 }]} onPress={async () => {
                try { if (Native?.clearSmsHistory) { await Native.clearSmsHistory(); fb('Histórico SMS limpo'); } else fb('clearSmsHistory indisponível', true); }
                catch (e: any) { fb(e?.message || String(e), true); }
              }}><Text style={L.btnT}>LIMPAR HISTÓRICO SMS</Text></Pressable>
            </View>
          </>
        )}
        {msg ? <Text style={err ? L.statusErr : L.status}>{msg}</Text> : null}
      </ScrollView>
    </View>
  );
}
